package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Component
public class SpotifyArtists {

    private static final Duration TIMEOUT = Duration.ofSeconds(4);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper json;
    private final String clientId;
    private final String clientSecret;
    private final Object tokenLock = new Object();
    private String token;
    private Instant tokenExpiry = Instant.EPOCH;

    public SpotifyArtists(ObjectMapper json, AfroTherapyProperties properties) {
        this.json = json;
        AfroTherapyProperties.Spotify spotify = properties.spotify();
        this.clientId = spotify.clientId().trim();
        this.clientSecret = spotify.clientSecret().trim();
    }

    public List<Found> search(String query) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        JsonNode body = get("/v1/search?type=artist&market=DE&limit=8&q=" + encoded);
        JsonNode items = body.path("artists").path("items");
        List<Found> found = new ArrayList<>();
        if (!items.isArray()) {
            return found;
        }
        for (JsonNode item : items) {
            Found artist = readArtist(item);
            if (artist != null) {
                found.add(artist);
            }
        }
        return found;
    }

    public Found artist(String id) {
        if (id == null || !id.matches("[A-Za-z0-9]{22}")) {
            throw new ApiException(400, "Choose an artist from the Spotify search.");
        }
        Found artist = readArtist(get("/v1/artists/" + id));
        if (artist == null) {
            throw new ApiException(400, "That artist is not available on Spotify.");
        }
        return artist;
    }

    private JsonNode get(String path) {
        return send(path, false);
    }

    private JsonNode send(String path, boolean refreshed) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.spotify.com" + path))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + accessToken(refreshed))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = exchange(request);
        if (response.statusCode() == 401 && !refreshed) {
            return send(path, true);
        }
        if (response.statusCode() == 404) {
            throw new ApiException(400, "That artist is not available on Spotify.");
        }
        if (response.statusCode() != 200) {
            throw new ApiException(503, "Spotify could not be searched.");
        }
        try {
            return json.readTree(response.body());
        } catch (Exception ex) {
            throw new ApiException(503, "Spotify could not be searched.");
        }
    }

    private String accessToken(boolean force) {
        if (!force && token != null && Instant.now().isBefore(tokenExpiry)) {
            return token;
        }
        synchronized (tokenLock) {
            if (!force && token != null && Instant.now().isBefore(tokenExpiry)) {
                return token;
            }
            if (clientId.isBlank() || clientSecret.isBlank()) {
                throw new ApiException(503, "Spotify search is not set up yet.");
            }
            String basic = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
                    .timeout(TIMEOUT)
                    .header("Authorization", "Basic " + basic)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                    .build();
            HttpResponse<String> response = exchange(request);
            if (response.statusCode() != 200) {
                throw new ApiException(503, "Spotify search is not set up yet.");
            }
            JsonNode body;
            try {
                body = json.readTree(response.body());
            } catch (Exception ex) {
                throw new ApiException(503, "Spotify could not be searched.");
            }
            String accessToken = body.path("access_token").asText("");
            if (accessToken.isBlank()) {
                throw new ApiException(503, "Spotify could not be searched.");
            }
            long expiresIn = body.path("expires_in").asLong(3600);
            token = accessToken;
            tokenExpiry = Instant.now().plusSeconds(Math.max(30, expiresIn - 60));
            return token;
        }
    }

    private HttpResponse<String> exchange(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new ApiException(503, "Spotify could not be searched.");
        }
    }

    private static Found readArtist(JsonNode body) {
        String id = body.path("id").asText("").trim();
        String name = body.path("name").asText("").trim();
        if (!id.matches("[A-Za-z0-9]{22}") || name.isBlank() || name.length() > 160) {
            return null;
        }
        String url = body.path("external_urls").path("spotify").asText("");
        if (!url.startsWith("https://open.spotify.com/artist/")) {
            url = "https://open.spotify.com/artist/" + id;
        }
        String image = "";
        JsonNode images = body.path("images");
        if (images.isArray() && !images.isEmpty()) {
            image = images.get(images.size() - 1).path("url").asText("");
        }
        if (!image.startsWith("https://") || image.contains(" ") || image.length() > 500) {
            image = "";
        }
        return new Found(id, name, url, image.isBlank() ? null : image);
    }

    public record Found(String id, String name, String url, String imageUrl) {
    }
}
