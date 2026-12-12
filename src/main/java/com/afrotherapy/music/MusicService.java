package com.afrotherapy.music;

import com.afrotherapy.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class MusicService {

    private final PlaylistRepository playlists;
    private final DjSessionRepository sessions;
    private final TalentProfileRepository profiles;
    private final MediaStorage media;

    public MusicService(
            PlaylistRepository playlists,
            DjSessionRepository sessions,
            TalentProfileRepository profiles,
            MediaStorage media
    ) {
        this.playlists = playlists;
        this.sessions = sessions;
        this.profiles = profiles;
        this.media = media;
    }

    @Transactional(readOnly = true)
    public List<MusicViews.PlaylistView> publicPlaylists() {
        return playlists.findAll().stream()
                .filter(playlist -> PublicationStatus.PUBLISHED.equals(playlist.getStatus()))
                .sorted(publicPlaylistOrder())
                .map(this::playlistView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MusicViews.SessionView> publicSessions() {
        return sessions.findAll().stream()
                .filter(this::distributable)
                .sorted(publicSessionOrder())
                .map(this::sessionView)
                .toList();
    }

    @Transactional(readOnly = true)
    public MusicViews.CommunityMusicView community(String communityId) {
        if (!CommunityCatalog.known(communityId)) {
            throw new ApiException(404, "Unknown musical community.");
        }
        String id = communityId;
        List<MusicViews.PlaylistView> communityPlaylists = playlists.findAll().stream()
                .filter(playlist -> id.equals(playlist.getCommunityId()))
                .filter(playlist -> PublicationStatus.PUBLISHED.equals(playlist.getStatus()))
                .sorted(publicPlaylistOrder())
                .map(this::playlistView)
                .toList();
        List<DjSession> communitySessions = sessions.findAll().stream()
                .filter(this::distributable)
                .filter(session -> session.getCommunityIds().contains(id))
                .sorted(publicSessionOrder())
                .toList();
        return new MusicViews.CommunityMusicView(
                id,
                communityPlaylists,
                communitySessions.stream().map(this::sessionView).toList(),
                artistsFrom(communityPlaylists),
                djsFrom(communitySessions)
        );
    }

    @Transactional(readOnly = true)
    public List<MusicViews.PlaylistView> adminPlaylists() {
        return playlists.findAll().stream()
                .sorted(Comparator.comparing(Playlist::getUpdatedAt, Comparator.reverseOrder()))
                .map(this::playlistView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MusicViews.SessionView> adminSessions() {
        return sessions.findAll().stream()
                .sorted(Comparator.comparing(DjSession::getUpdatedAt, Comparator.reverseOrder()))
                .map(this::sessionView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MusicViews.ProfileView> profiles() {
        return profiles.findAllByOrderByNameAsc().stream().map(MusicViews.ProfileView::from).toList();
    }

    @Transactional(readOnly = true)
    public int playlistCount() {
        return (int) playlists.count();
    }

    @Transactional(readOnly = true)
    public int sessionCount() {
        return (int) sessions.count();
    }

    @Transactional
    public MusicViews.PlaylistView createPlaylist(MusicRequests.PlaylistRequest request) {
        Instant now = Instant.now();
        Playlist playlist = new Playlist();
        playlist.setId(UUID.randomUUID().toString());
        playlist.setStatus(PublicationStatus.DRAFT);
        playlist.setCreatedAt(now);
        playlist.setUpdatedAt(now);
        applyPlaylist(playlist, request, false);
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.PlaylistView updatePlaylist(String id, MusicRequests.PlaylistRequest request) {
        Playlist playlist = loadPlaylist(id);
        applyPlaylist(playlist, request, PublicationStatus.PUBLISHED.equals(playlist.getStatus()));
        playlist.setUpdatedAt(Instant.now());
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.PlaylistView publishPlaylist(String id) {
        Playlist playlist = loadPlaylist(id);
        requirePublishablePlaylist(playlist);
        playlist.setStatus(PublicationStatus.PUBLISHED);
        playlist.setPublishedAt(Instant.now());
        playlist.setUpdatedAt(playlist.getPublishedAt());
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.PlaylistView unpublishPlaylist(String id) {
        Playlist playlist = loadPlaylist(id);
        if (!PublicationStatus.PUBLISHED.equals(playlist.getStatus())) {
            throw new ApiException(400, "Only a published playlist can be unpublished.");
        }
        playlist.setStatus(PublicationStatus.UNPUBLISHED);
        playlist.setUpdatedAt(Instant.now());
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.PlaylistView archivePlaylist(String id) {
        Playlist playlist = loadPlaylist(id);
        playlist.setStatus(PublicationStatus.ARCHIVED);
        playlist.setUpdatedAt(Instant.now());
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.PlaylistView restorePlaylist(String id) {
        Playlist playlist = loadPlaylist(id);
        if (!PublicationStatus.ARCHIVED.equals(playlist.getStatus())) {
            throw new ApiException(400, "Only an archived playlist can be restored.");
        }
        playlist.setStatus(PublicationStatus.DRAFT);
        playlist.setUpdatedAt(Instant.now());
        return playlistView(playlists.save(playlist));
    }

    @Transactional
    public MusicViews.SessionView createSession(MusicRequests.SessionRequest request) {
        Instant now = Instant.now();
        DjSession session = new DjSession();
        session.setId(UUID.randomUUID().toString());
        session.setStatus(PublicationStatus.DRAFT);
        session.setCreatedAt(now);
        session.setUpdatedAt(now);
        applySession(session, request, false);
        return sessionView(sessions.save(session));
    }

    @Transactional
    public MusicViews.SessionView updateSession(String id, MusicRequests.SessionRequest request) {
        DjSession session = loadSession(id);
        applySession(session, request, PublicationStatus.PUBLISHED.equals(session.getStatus()));
        session.setUpdatedAt(Instant.now());
        return sessionView(sessions.save(session));
    }

    @Transactional
    public MusicViews.SessionView publishSession(String id) {
        DjSession session = loadSession(id);
        requireDistributable(session);
        requirePublishableSession(session);
        session.setStatus(PublicationStatus.PUBLISHED);
        session.setPublishedAt(Instant.now());
        session.setUpdatedAt(session.getPublishedAt());
        return sessionView(sessions.save(session));
    }

    @Transactional
    public MusicViews.SessionView unpublishSession(String id) {
        DjSession session = loadSession(id);
        if (!PublicationStatus.PUBLISHED.equals(session.getStatus())) {
            throw new ApiException(400, "Only a published session can be unpublished.");
        }
        session.setStatus(PublicationStatus.UNPUBLISHED);
        session.setUpdatedAt(Instant.now());
        return sessionView(sessions.save(session));
    }

    @Transactional
    public MusicViews.SessionView archiveSession(String id) {
        DjSession session = loadSession(id);
        session.setStatus(PublicationStatus.ARCHIVED);
        session.setUpdatedAt(Instant.now());
        return sessionView(sessions.save(session));
    }

    @Transactional
    public MusicViews.SessionView restoreSession(String id) {
        DjSession session = loadSession(id);
        if (!PublicationStatus.ARCHIVED.equals(session.getStatus())) {
            throw new ApiException(400, "Only an archived session can be restored.");
        }
        session.setStatus(PublicationStatus.DRAFT);
        session.setUpdatedAt(Instant.now());
        return sessionView(sessions.save(session));
    }

    private void applyPlaylist(Playlist playlist, MusicRequests.PlaylistRequest request, boolean live) {
        playlist.setTitle(request.title().trim());
        playlist.setDescription(MusicRules.text(request.description(), 2000));
        playlist.setCommunityId(MusicRules.communityId(request.communityId()));
        playlist.setSpotifyUrl(MusicRules.spotifyPlaylist(request.spotifyUrl(), live));
        playlist.setCoverStorageName(imageName(request.coverStorageName()));
        playlist.setFeatured(Boolean.TRUE.equals(request.featured()));
        replaceArtists(playlist, request.artists());
        if (live) {
            requirePublishablePlaylist(playlist);
        }
    }

    private void applySession(DjSession session, MusicRequests.SessionRequest request, boolean live) {
        claimSessionNumber(session, request.sessionNumber());
        session.setTitle(request.title().trim());
        session.setDj(resolveProfile(request.djName(), request.djLink(), "DJ"));
        session.getCommunityIds().clear();
        session.getCommunityIds().addAll(MusicRules.communityIds(request.communityIds()));
        String permission = MusicRules.permission(request.djPermission());
        String rights = MusicRules.rights(request.rightsStatus());
        if (live && (!"GRANTED".equals(permission) || !"CLEARED".equals(rights))) {
            throw new ApiException(400, "Unpublish the session before withdrawing distribution approval.");
        }
        session.setDjPermission(permission);
        session.setRightsStatus(rights);
        session.setCountryCode(MusicRules.country(request.countryCode(), live));
        session.setThumbnailStorageName(imageName(request.thumbnailStorageName()));
        session.setYoutubeUrl(MusicRules.youtubeVideo(request.youtubeUrl(), live));
        session.setDuration(MusicRules.duration(request.duration(), live));
        session.setTracklist(MusicRules.text(request.tracklist(), 8000));
        session.setRecordedOn(request.recordedOn());
        session.setPublicationDate(request.publicationDate());
        session.setFeatured(Boolean.TRUE.equals(request.featured()));
        if (live) {
            requirePublishableSession(session);
        }
    }

    private void requirePublishablePlaylist(Playlist playlist) {
        if (!StringUtils.hasText(playlist.getDescription())) {
            throw new ApiException(400, "Add a description before publishing.");
        }
        MusicRules.spotifyPlaylist(playlist.getSpotifyUrl(), true);
        MusicRules.communityId(playlist.getCommunityId());
    }

    private void requirePublishableSession(DjSession session) {
        MusicRules.youtubeVideo(session.getYoutubeUrl(), true);
        MusicRules.duration(session.getDuration(), true);
        MusicRules.country(session.getCountryCode(), true);
        if (!StringUtils.hasText(session.getTracklist())) {
            throw new ApiException(400, "Add the tracklist before publishing.");
        }
        if (session.getRecordedOn() == null || session.getPublicationDate() == null) {
            throw new ApiException(400, "Add the recording date and the publication date before publishing.");
        }
        if (session.getCommunityIds().isEmpty()) {
            throw new ApiException(400, "Choose at least one musical community.");
        }
    }

    private void requireDistributable(DjSession session) {
        if (!"GRANTED".equals(session.getDjPermission())) {
            throw new ApiException(400, "DJ publication permission has to be granted before this session can go live.");
        }
        if (!"CLEARED".equals(session.getRightsStatus())) {
            throw new ApiException(400, "Music rights have to be cleared before this session can go live.");
        }
    }

    private boolean distributable(DjSession session) {
        return PublicationStatus.PUBLISHED.equals(session.getStatus())
                && "GRANTED".equals(session.getDjPermission())
                && "CLEARED".equals(session.getRightsStatus());
    }

    private void claimSessionNumber(DjSession session, int number) {
        sessions.findBySessionNumber(number).ifPresent(existing -> {
            if (!existing.getId().equals(session.getId())) {
                throw new ApiException(400, "That session number is already used.");
            }
        });
        session.setSessionNumber(number);
    }

    private void replaceArtists(Playlist playlist, List<MusicRequests.ProfileInput> inputs) {
        Map<String, TalentProfile> unique = new LinkedHashMap<>();
        if (inputs != null) {
            for (MusicRequests.ProfileInput input : inputs) {
                if (input == null || !StringUtils.hasText(input.name())) {
                    continue;
                }
                TalentProfile profile = resolveProfile(input.name(), input.link(), "ARTIST");
                unique.put(profile.getId(), profile);
            }
        }
        playlist.getArtists().clear();
        playlist.getArtists().addAll(unique.values());
    }

    private TalentProfile resolveProfile(String name, String link, String role) {
        String display = MusicRules.displayName(name, "DJ".equals(role) ? "DJ name" : "Artist name");
        String normalized = display.toLowerCase(Locale.ROOT);
        TalentProfile profile = profiles.findByRoleAndNormalizedName(role, normalized).orElseGet(() -> {
            TalentProfile created = new TalentProfile();
            created.setId(UUID.randomUUID().toString());
            created.setRole(role);
            created.setCreatedAt(Instant.now());
            created.setNormalizedName(normalized);
            return created;
        });
        profile.setName(display);
        profile.setNormalizedName(normalized);
        profile.setLink(MusicRules.httpsLink(link));
        return profiles.save(profile);
    }

    private String imageName(String name) {
        if (!StringUtils.hasText(name)) {
            return null;
        }
        String trimmed = name.trim();
        if (!media.exists(trimmed)) {
            throw new ApiException(400, "That image is not in the library. Upload it again.");
        }
        return trimmed;
    }

    private Playlist loadPlaylist(String id) {
        return playlists.findById(id).orElseThrow(() -> new ApiException(404, "Playlist not found."));
    }

    private DjSession loadSession(String id) {
        return sessions.findById(id).orElseThrow(() -> new ApiException(404, "DJ session not found."));
    }

    private MusicViews.PlaylistView playlistView(Playlist playlist) {
        return new MusicViews.PlaylistView(
                playlist.getId(),
                playlist.getTitle(),
                playlist.getDescription(),
                playlist.getCommunityId(),
                playlist.getSpotifyUrl(),
                playlist.getCoverStorageName(),
                mediaUrl(playlist.getCoverStorageName()),
                playlist.isFeatured(),
                playlist.getStatus(),
                playlist.getArtists().stream().map(MusicViews.ProfileView::from).toList(),
                playlist.getPublishedAt(),
                playlist.getUpdatedAt()
        );
    }

    private MusicViews.SessionView sessionView(DjSession session) {
        return new MusicViews.SessionView(
                session.getId(),
                session.getSessionNumber(),
                session.getTitle(),
                session.getDj() == null ? null : MusicViews.ProfileView.from(session.getDj()),
                List.copyOf(session.getCommunityIds()),
                session.getCountryCode(),
                CountryCatalog.name(session.getCountryCode()),
                CountryCatalog.flag(session.getCountryCode()),
                session.getThumbnailStorageName(),
                mediaUrl(session.getThumbnailStorageName()),
                session.getYoutubeUrl(),
                session.getDuration(),
                session.getTracklist(),
                session.getRecordedOn(),
                session.getPublicationDate(),
                session.getDjPermission(),
                session.getRightsStatus(),
                session.isFeatured(),
                session.getStatus(),
                session.getPublishedAt(),
                session.getUpdatedAt()
        );
    }

    private String mediaUrl(String id) {
        if (!StringUtils.hasText(id)) {
            return null;
        }
        return "/api/v1/media/" + id;
    }

    private List<MusicViews.ProfileView> artistsFrom(List<MusicViews.PlaylistView> communityPlaylists) {
        Map<String, MusicViews.ProfileView> unique = new LinkedHashMap<>();
        for (MusicViews.PlaylistView playlist : communityPlaylists) {
            for (MusicViews.ProfileView artist : playlist.artists()) {
                unique.putIfAbsent(artist.id(), artist);
            }
        }
        return new ArrayList<>(unique.values());
    }

    private List<MusicViews.ProfileView> djsFrom(List<DjSession> communitySessions) {
        Map<String, MusicViews.ProfileView> unique = new LinkedHashMap<>();
        for (DjSession session : communitySessions) {
            if (session.getDj() != null) {
                MusicViews.ProfileView view = MusicViews.ProfileView.from(session.getDj());
                unique.putIfAbsent(view.id(), view);
            }
        }
        return new ArrayList<>(unique.values());
    }

    private Comparator<Playlist> publicPlaylistOrder() {
        return Comparator.comparing(Playlist::isFeatured).reversed()
                .thenComparing(Playlist::getTitle, String.CASE_INSENSITIVE_ORDER);
    }

    private Comparator<DjSession> publicSessionOrder() {
        return Comparator.comparing(DjSession::isFeatured).reversed()
                .thenComparing(Comparator.comparingInt(DjSession::getSessionNumber).reversed());
    }
}
