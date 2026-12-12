package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyArtistLink {

    private static final Pattern ARTIST = Pattern.compile("/artist/([A-Za-z0-9]{22})(?:/|$)");
    private static final Pattern SPOTIFY_URI = Pattern.compile("^spotify:artist:([A-Za-z0-9]{22})$");

    private SpotifyArtistLink() {
    }

    public static String id(String value) {
        if (!StringUtils.hasText(value)) {
            throw new ApiException(400, "Paste a Spotify artist link.");
        }
        String raw = value.trim();
        Matcher uri = SPOTIFY_URI.matcher(raw);
        if (uri.matches()) {
            return uri.group(1);
        }
        URI parsed;
        try {
            parsed = URI.create(raw);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(400, "Paste a Spotify artist link.");
        }
        String host = parsed.getHost() == null ? "" : parsed.getHost().toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) {
            host = host.substring(4);
        }
        if (!"https".equalsIgnoreCase(parsed.getScheme()) || !"open.spotify.com".equals(host)) {
            throw new ApiException(400, "Use an artist link from open.spotify.com.");
        }
        String path = parsed.getPath() == null ? "" : parsed.getPath();
        Matcher matcher = ARTIST.matcher(path);
        if (!matcher.find()) {
            throw new ApiException(400, "Use the artist's Spotify page, not a song, album or playlist.");
        }
        return matcher.group(1);
    }

    static String canonical(String id) {
        return "https://open.spotify.com/artist/" + id;
    }
}
