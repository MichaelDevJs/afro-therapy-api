package com.afrotherapy.screen;

import com.afrotherapy.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ScreenService {

    static final Set<String> CHANNELS = Set.of(
            "WEBSITE_HERO",
            "STAGE_SCREEN",
            "VENUE_SCREEN",
            "SPONSOR_SCREEN",
            "PROMOTIONAL_SCREEN"
    );

    private static final Set<String> KINDS = Set.of(
            "IMAGE", "VIDEO", "TEXT", "COUNTDOWN", "ANNOUNCEMENT",
            "VOTING", "WRISTBAND", "SPONSOR", "BRAND", "RECRUITMENT"
    );

    private static final int MAX_IMAGE = 8 * 1024 * 1024;
    private static final int MAX_VIDEO = 18 * 1024 * 1024;

    private final ScreenPlaylistRepository playlists;
    private final ScreenSlideRepository slides;
    private final MediaAssetRepository assets;
    private final ScreenFileStore files;

    public ScreenService(
            ScreenPlaylistRepository playlists,
            ScreenSlideRepository slides,
            MediaAssetRepository assets,
            ScreenFileStore files
    ) {
        this.playlists = playlists;
        this.slides = slides;
        this.assets = assets;
        this.files = files;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicChannel(String channel) {
        String name = channel(channel);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("channel", name);
        body.put("slides", List.of());
        ScreenPlaylist playlist = playlists.findByChannelAndStatusOrderByUpdatedAtDesc(name, ScreenPlaylist.PUBLISHED)
                .stream()
                .findFirst()
                .orElse(null);
        if (playlist == null) {
            return body;
        }
        Instant now = Instant.now();
        List<Map<String, Object>> visible = new ArrayList<>();
        for (ScreenSlide slide : slides.findByPlaylistIdOrderBySortOrderAsc(playlist.getId())) {
            if (visible(slide, now)) {
                visible.add(slideView(slide, true));
            }
        }
        body.put("playlistId", playlist.getId());
        body.put("name", playlist.getName());
        body.put("slides", visible);
        return body;
    }

    @Transactional(readOnly = true)
    public Stored publicFile(String id) {
        MediaAsset asset = assets.findById(id).orElseThrow(() -> new ApiException(404, "That file could not be found."));
        if (!usedPublicly(asset.getId(), Instant.now())) {
            throw new ApiException(404, "That file could not be found.");
        }
        return load(asset);
    }

    @Transactional(readOnly = true)
    public Stored adminFile(String id) {
        MediaAsset asset = assets.findById(id).orElseThrow(() -> new ApiException(404, "That file could not be found."));
        return load(asset);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminPlaylists() {
        return playlists.findAllByOrderByUpdatedAtDesc().stream().map(this::playlistSummary).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> adminPlaylist(String id) {
        ScreenPlaylist playlist = requirePlaylist(id);
        Map<String, Object> body = playlistSummary(playlist);
        body.put("slides", slides.findByPlaylistIdOrderBySortOrderAsc(id).stream().map(slide -> slideView(slide, false)).toList());
        body.put("assets", assets.findAllByOrderByCreatedAtDesc().stream().map(this::assetView).toList());
        return body;
    }

    @Transactional
    public Map<String, Object> createPlaylist(ScreenRequests.PlaylistWrite request) {
        ScreenPlaylist playlist = new ScreenPlaylist();
        playlist.setId(UUID.randomUUID().toString());
        playlist.setName(request.name().trim());
        playlist.setChannel(channel(request.channel()));
        playlist.setStatus(ScreenPlaylist.DRAFT);
        Instant now = Instant.now();
        playlist.setCreatedAt(now);
        playlist.setUpdatedAt(now);
        return playlistSummary(playlists.save(playlist));
    }

    @Transactional
    public Map<String, Object> updatePlaylist(String id, ScreenRequests.PlaylistUpdate request) {
        ScreenPlaylist playlist = requirePlaylist(id);
        playlist.setName(request.name().trim());
        playlist.setChannel(channel(request.channel()));
        applyPlaylistStatus(playlist, request.status());
        playlist.setUpdatedAt(Instant.now());
        return playlistSummary(playlists.save(playlist));
    }

    @Transactional
    public MediaAsset store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "Choose an image or video to upload.");
        }
        byte[] bytes = read(file);
        Detected detected = detect(bytes);
        if (detected == null) {
            throw new ApiException(400, "Upload a JPEG, PNG, WebP, MP4 or WebM file.");
        }
        int limit = MediaAsset.VIDEO.equals(detected.kind) ? MAX_VIDEO : MAX_IMAGE;
        if (bytes.length > limit) {
            throw new ApiException(400, MediaAsset.VIDEO.equals(detected.kind)
                    ? "Videos must be 18 MB or smaller."
                    : "Images must be 8 MB or smaller.");
        }
        String storageName = UUID.randomUUID() + "." + detected.extension;
        files.write(storageName, bytes);
        MediaAsset asset = new MediaAsset();
        asset.setId(UUID.randomUUID().toString());
        asset.setKind(detected.kind);
        asset.setStorageName(storageName);
        asset.setContentType(detected.contentType);
        asset.setByteSize(bytes.length);
        asset.setCreatedAt(Instant.now());
        return assets.save(asset);
    }

    @Transactional
    public Map<String, Object> saveSlide(String id, ScreenRequests.SlideWrite request) {
        ScreenPlaylist playlist = requirePlaylist(request.playlistId());
        ScreenSlide slide = id == null ? new ScreenSlide() : slides.findById(id)
                .orElseThrow(() -> new ApiException(404, "Slide not found."));
        if (id == null) {
            slide.setId(UUID.randomUUID().toString());
            slide.setSortOrder(slides.findByPlaylistIdOrderBySortOrderAsc(playlist.getId()).size());
        } else if (!playlist.getId().equals(slide.getPlaylistId())) {
            throw new ApiException(400, "That slide belongs to another playlist.");
        }
        String kind = request.kind().trim().toUpperCase(Locale.ROOT);
        if (!KINDS.contains(kind)) {
            throw new ApiException(400, "Choose a slide type from the list.");
        }
        slide.setPlaylistId(playlist.getId());
        slide.setKind(kind);
        slide.setHeadline(blank(request.headline()));
        slide.setDescription(blank(request.description()));
        slide.setOverlay(blank(request.overlay()));
        slide.setCtaLabel(blank(request.ctaLabel()));
        slide.setCtaHref(link(request.ctaHref()));
        slide.setBackground(colour(request.background()));
        slide.setMediaPosition(position(request.mediaPosition()));
        slide.setDurationMs(request.durationMs() == null ? 8000 : request.durationMs());
        slide.setTransition(transition(request.transition()));
        slide.setPublishAt(instant(request.publishAt()));
        slide.setUnpublishAt(instant(request.unpublishAt()));
        slide.setCountdownAt(instant(request.countdownAt()));
        slide.setDesktopAssetId(assetId(request.desktopAssetId()));
        slide.setMobileAssetId(assetId(request.mobileAssetId()));
        slide.setStillAssetId(assetId(request.stillAssetId()));
        slide.setShowWordmark(request.showWordmark() == null || request.showWordmark());
        slide.setShowSymbol(Boolean.TRUE.equals(request.showSymbol()));
        String status = request.status() == null ? ScreenSlide.DRAFT : request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of(ScreenSlide.DRAFT, ScreenSlide.PUBLISHED).contains(status)) {
            throw new ApiException(400, "Choose draft or published.");
        }
        slide.setStatus(status);
        playlist.setUpdatedAt(Instant.now());
        playlists.save(playlist);
        return slideView(slides.save(slide), false);
    }

    @Transactional
    public Map<String, Object> setSlideStatus(String id, String status) {
        ScreenSlide slide = slides.findById(id).orElseThrow(() -> new ApiException(404, "Slide not found."));
        String next = status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of(ScreenSlide.DRAFT, ScreenSlide.PUBLISHED).contains(next)) {
            throw new ApiException(400, "Choose draft or published.");
        }
        slide.setStatus(next);
        return slideView(slides.save(slide), false);
    }

    @Transactional
    public Map<String, Object> reorder(String playlistId, List<String> slideIds) {
        requirePlaylist(playlistId);
        List<ScreenSlide> rows = slides.findByPlaylistIdOrderBySortOrderAsc(playlistId);
        if (rows.size() != slideIds.size() || slideIds.stream().distinct().count() != slideIds.size()
                || !rows.stream().map(ScreenSlide::getId).collect(java.util.stream.Collectors.toSet()).equals(Set.copyOf(slideIds))) {
            throw new ApiException(400, "Include every slide in this playlist.");
        }
        Map<String, ScreenSlide> byId = new LinkedHashMap<>();
        rows.forEach(row -> byId.put(row.getId(), row));
        int order = 0;
        for (String slideId : slideIds) {
            byId.get(slideId).setSortOrder(order++);
        }
        slides.saveAll(rows);
        return adminPlaylist(playlistId);
    }

    private void applyPlaylistStatus(ScreenPlaylist playlist, String status) {
        String next = status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of(ScreenPlaylist.DRAFT, ScreenPlaylist.PUBLISHED).contains(next)) {
            throw new ApiException(400, "Choose draft or published.");
        }
        if (ScreenPlaylist.PUBLISHED.equals(next)) {
            for (ScreenPlaylist other : playlists.findByChannelAndStatusOrderByUpdatedAtDesc(playlist.getChannel(), ScreenPlaylist.PUBLISHED)) {
                if (!other.getId().equals(playlist.getId())) {
                    other.setStatus(ScreenPlaylist.DRAFT);
                    other.setUpdatedAt(Instant.now());
                    playlists.save(other);
                }
            }
        }
        playlist.setStatus(next);
    }

    private boolean visible(ScreenSlide slide, Instant now) {
        if (!ScreenSlide.PUBLISHED.equals(slide.getStatus())) {
            return false;
        }
        if (slide.getPublishAt() != null && slide.getPublishAt().isAfter(now)) {
            return false;
        }
        return slide.getUnpublishAt() == null || slide.getUnpublishAt().isAfter(now);
    }

    private boolean usedPublicly(String assetId, Instant now) {
        for (ScreenPlaylist playlist : playlists.findAll()) {
            if (!ScreenPlaylist.PUBLISHED.equals(playlist.getStatus())) {
                continue;
            }
            for (ScreenSlide slide : slides.findByPlaylistIdOrderBySortOrderAsc(playlist.getId())) {
                if (!visible(slide, now)) {
                    continue;
                }
                if (assetId.equals(slide.getDesktopAssetId())
                        || assetId.equals(slide.getMobileAssetId())
                        || assetId.equals(slide.getStillAssetId())) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<String, Object> slideView(ScreenSlide slide, boolean publishedOnly) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", slide.getId());
        row.put("playlistId", slide.getPlaylistId());
        row.put("sortOrder", slide.getSortOrder());
        row.put("status", slide.getStatus());
        row.put("kind", slide.getKind());
        row.put("headline", slide.getHeadline());
        row.put("description", slide.getDescription());
        row.put("overlay", slide.getOverlay());
        row.put("ctaLabel", slide.getCtaLabel());
        row.put("ctaHref", slide.getCtaHref());
        row.put("background", slide.getBackground());
        row.put("position", slide.getMediaPosition());
        row.put("durationMs", slide.getDurationMs());
        row.put("transition", slide.getTransition());
        row.put("publishAt", slide.getPublishAt());
        row.put("unpublishAt", slide.getUnpublishAt());
        row.put("countdownAt", slide.getCountdownAt());
        row.put("showWordmark", slide.isShowWordmark());
        row.put("showSymbol", slide.isShowSymbol());
        String prefix = publishedOnly ? "/api/v1/screen/media/" : null;
        row.put("desktop", assetRef(slide.getDesktopAssetId(), prefix));
        row.put("mobile", assetRef(slide.getMobileAssetId(), prefix));
        row.put("still", assetRef(slide.getStillAssetId(), prefix));
        if (!publishedOnly) {
            row.put("desktopAssetId", slide.getDesktopAssetId());
            row.put("mobileAssetId", slide.getMobileAssetId());
            row.put("stillAssetId", slide.getStillAssetId());
        }
        return row;
    }

    private Map<String, Object> assetRef(String id, String publicPrefix) {
        if (!StringUtils.hasText(id)) {
            return null;
        }
        MediaAsset asset = assets.findById(id).orElse(null);
        if (asset == null) {
            return null;
        }
        Map<String, Object> row = assetView(asset);
        if (publicPrefix != null) {
            row.put("url", publicPrefix + asset.getId());
        }
        return row;
    }

    private Map<String, Object> assetView(MediaAsset asset) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", asset.getId());
        row.put("kind", asset.getKind());
        row.put("contentType", asset.getContentType());
        row.put("byteSize", asset.getByteSize());
        return row;
    }

    private Map<String, Object> playlistSummary(ScreenPlaylist playlist) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", playlist.getId());
        row.put("name", playlist.getName());
        row.put("channel", playlist.getChannel());
        row.put("status", playlist.getStatus());
        row.put("updatedAt", playlist.getUpdatedAt());
        return row;
    }

    private Stored load(MediaAsset asset) {
        return new Stored(files.read(asset.getStorageName()), asset.getContentType());
    }

    private ScreenPlaylist requirePlaylist(String id) {
        return playlists.findById(id).orElseThrow(() -> new ApiException(404, "Playlist not found."));
    }

    private String assetId(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String id = value.trim();
        if (assets.findById(id).isEmpty()) {
            throw new ApiException(400, "Choose a file from the library.");
        }
        return id;
    }

    private static String channel(String value) {
        String name = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!CHANNELS.contains(name)) {
            throw new ApiException(404, "That screen is not available.");
        }
        return name;
    }

    private static String colour(String value) {
        String colour = StringUtils.hasText(value) ? value.trim() : "#111111";
        if (!colour.matches("#[0-9A-Fa-f]{6}")) {
            throw new ApiException(400, "Use a background colour like #111111.");
        }
        return colour.toLowerCase(Locale.ROOT);
    }

    private static String position(String value) {
        String position = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : "COVER";
        if (!Set.of("COVER", "CONTAIN", "CENTER").contains(position)) {
            throw new ApiException(400, "Choose cover, contain or center.");
        }
        return position;
    }

    private static String transition(String value) {
        String transition = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : "FADE";
        if (!Set.of("CUT", "FADE").contains(transition)) {
            throw new ApiException(400, "Choose cut or fade.");
        }
        return transition;
    }

    private static String link(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String href = value.trim();
        boolean sitePath = href.startsWith("/") && !href.startsWith("//");
        boolean https = href.startsWith("https://");
        if (!sitePath && !https) {
            throw new ApiException(400, "A button can link to a page on this site or an https address.");
        }
        return href;
    }

    private static Instant instant(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new ApiException(400, "Use a date and time.");
        }
    }

    private static String blank(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(400, "That file could not be read.");
        }
    }

    private static Detected detect(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47) {
            return new Detected(MediaAsset.IMAGE, "png", "image/png");
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return new Detected(MediaAsset.IMAGE, "jpg", "image/jpeg");
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return new Detected(MediaAsset.IMAGE, "webp", "image/webp");
        }
        if (bytes.length >= 12 && bytes[0] == 0x1A && bytes[1] == 0x45 && bytes[2] == (byte) 0xDF && bytes[3] == (byte) 0xA3) {
            return new Detected(MediaAsset.VIDEO, "webm", "video/webm");
        }
        int window = Math.min(bytes.length, 32);
        for (int index = 0; index < window - 3; index++) {
            if (bytes[index] == 'f' && bytes[index + 1] == 't' && bytes[index + 2] == 'y' && bytes[index + 3] == 'p') {
                return new Detected(MediaAsset.VIDEO, "mp4", "video/mp4");
            }
        }
        return null;
    }

    public record Stored(byte[] bytes, String contentType) {
    }

    private record Detected(String kind, String extension, String contentType) {
    }
}
