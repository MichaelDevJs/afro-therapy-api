package com.afrotherapy.music;

import com.afrotherapy.common.ApiException;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * URL checks stay local. Spotify and YouTube are not called.
 * Keep the host and id rules aligned with AT-Frontend/lib/music.js.
 */
public final class MusicRules {

    private static final Pattern SPOTIFY_PLAYLIST = Pattern.compile("/playlist/([A-Za-z0-9]{22})/?$");
    private static final Pattern YOUTUBE_ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");
    private static final Set<String> PERMISSIONS = Set.of("PENDING", "GRANTED", "DENIED");
    private static final Set<String> RIGHTS = Set.of("PENDING", "CLEARED", "DENIED");

    private MusicRules() {
    }

    public static String communityId(String value) {
        String id = value == null ? "" : value.trim();
        if (!CommunityCatalog.known(id)) {
            throw new ApiException(400, "Choose a musical community from the XFRORAVE catalogue.");
        }
        return id;
    }

    public static List<String> communityIds(List<String> values) {
        if (values == null || values.isEmpty()) {
            throw new ApiException(400, "Choose at least one musical community.");
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            unique.add(communityId(value));
        }
        return new ArrayList<>(unique);
    }

    public static String spotifyPlaylist(String value, boolean required) {
        if (!StringUtils.hasText(value)) {
            if (required) {
                throw new ApiException(400, "Add the Spotify playlist link before publishing.");
            }
            return null;
        }
        URI uri = httpsUri(value, "Enter a Spotify playlist link.");
        if (!"open.spotify.com".equals(host(uri))) {
            throw new ApiException(400, "Use a link from open.spotify.com.");
        }
        Matcher matcher = SPOTIFY_PLAYLIST.matcher(uri.getPath() == null ? "" : uri.getPath());
        if (!matcher.find()) {
            throw new ApiException(400, "That Spotify link is not a playlist.");
        }
        return "https://open.spotify.com/playlist/" + matcher.group(1);
    }

    public static String youtubeVideo(String value, boolean required) {
        if (!StringUtils.hasText(value)) {
            if (required) {
                throw new ApiException(400, "Add the YouTube video link before publishing.");
            }
            return null;
        }
        URI uri = httpsUri(value, "Enter a YouTube video link.");
        String id = youtubeId(uri);
        if (id == null) {
            throw new ApiException(400, "That YouTube link is not a video.");
        }
        return "https://www.youtube.com/watch?v=" + id;
    }

    public static String duration(String value, boolean required) {
        if (!StringUtils.hasText(value)) {
            if (required) {
                throw new ApiException(400, "Add the duration before publishing.");
            }
            return null;
        }
        String trimmed = value.trim();
        String[] parts = trimmed.split(":");
        if (parts.length < 2 || parts.length > 3) {
            throw new ApiException(400, "Duration should look like 58:20 or 1:12:04.");
        }
        try {
            int seconds = Integer.parseInt(parts[parts.length - 1]);
            int minutes = Integer.parseInt(parts[parts.length - 2]);
            int hours = parts.length == 3 ? Integer.parseInt(parts[0]) : 0;
            if (parts[parts.length - 1].length() != 2 || seconds > 59 || minutes < 0 || hours < 0) {
                throw new NumberFormatException();
            }
            if (parts.length == 3 && (parts[1].length() != 2 || minutes > 59)) {
                throw new NumberFormatException();
            }
            if (parts.length == 2 && minutes > 599) {
                throw new NumberFormatException();
            }
            int total = hours * 3600 + minutes * 60 + seconds;
            if (hours > 12 || total <= 0 || total > 12 * 3600) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new ApiException(400, "Duration should look like 58:20 or 1:12:04.");
        }
        return trimmed;
    }

    public static String httpsLink(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        URI uri = httpsUri(value, "Profile links have to start with https://.");
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new ApiException(400, "Profile links have to start with https://.");
        }
        return uri.toString();
    }

    public static String country(String value, boolean required) {
        if (!StringUtils.hasText(value)) {
            if (required) {
                throw new ApiException(400, "Choose a country flag before publishing.");
            }
            return null;
        }
        String code = value.trim().toUpperCase(Locale.ROOT);
        if (!CountryCatalog.known(code)) {
            throw new ApiException(400, "Choose a country flag from the list.");
        }
        return code;
    }

    public static String permission(String value) {
        return choice(value, PERMISSIONS, "PENDING", "DJ publication permission must be pending, granted or denied.");
    }

    public static String rights(String value) {
        return choice(value, RIGHTS, "PENDING", "Music rights clearance must be pending, cleared or denied.");
    }

    public static String text(String value, int max) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new ApiException(400, "That text is too long.");
        }
        return trimmed;
    }

    public static String displayName(String value, String label) {
        String name = text(value, 120);
        if (name == null) {
            throw new ApiException(400, label + " is required.");
        }
        return name.replaceAll("\\s+", " ");
    }

    private static String choice(String value, Set<String> allowed, String fallback, String message) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new ApiException(400, message);
        }
        return normalized;
    }

    private static URI httpsUri(String value, String message) {
        try {
            URI uri = URI.create(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || host(uri).isBlank()) {
                throw new ApiException(400, message);
            }
            return uri;
        } catch (IllegalArgumentException ex) {
            throw new ApiException(400, message);
        }
    }

    private static String host(URI uri) {
        if (uri.getHost() == null) {
            return "";
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    private static String youtubeId(URI uri) {
        String host = host(uri);
        String path = uri.getPath() == null ? "" : uri.getPath();
        String[] parts = path.split("/");
        if ("youtu.be".equals(host)) {
            if (parts.length == 2) {
                return validYoutubeId(parts[1]);
            }
            return null;
        }
        if (!"youtube.com".equals(host) && !"m.youtube.com".equals(host)
                && !"music.youtube.com".equals(host) && !"youtube-nocookie.com".equals(host)) {
            return null;
        }
        if ("/watch".equals(path) || "/watch/".equals(path)) {
            return validYoutubeId(queryValue(uri.getRawQuery(), "v"));
        }
        if (parts.length == 3 && ("embed".equals(parts[1]) || "shorts".equals(parts[1])
                || "live".equals(parts[1]) || "v".equals(parts[1]))) {
            return validYoutubeId(parts[2]);
        }
        return null;
    }

    private static String validYoutubeId(String value) {
        if (value == null || !YOUTUBE_ID.matcher(value).matches()) {
            return null;
        }
        return value;
    }

    private static String queryValue(String query, String name) {
        if (query == null || query.isBlank()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int split = pair.indexOf('=');
            if (split <= 0) {
                continue;
            }
            if (name.equals(pair.substring(0, split))) {
                return pair.substring(split + 1);
            }
        }
        return null;
    }
}
