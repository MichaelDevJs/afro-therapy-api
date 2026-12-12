package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class CityAskService {

    private static final Pattern PLACE = Pattern.compile("^[\\p{L}][\\p{L} .'\\-]{1,79}$");
    private static final Pattern PERSON = Pattern.compile("^[\\p{L}][\\p{L} '\\-]{0,39}$");

    private final CityAskRepository asks;
    private final CityAskNameRepository names;
    private final SpotifyArtists spotify;

    public CityAskService(CityAskRepository asks, CityAskNameRepository names, SpotifyArtists spotify) {
        this.asks = asks;
        this.names = names;
        this.spotify = spotify;
    }

    public List<Map<String, String>> search(String query) {
        String name = query == null ? "" : query.trim();
        if (name.length() < 2 || name.length() > 80) {
            throw new ApiException(400, "Type at least two letters of the artist name.");
        }
        return spotify.search(name).stream().map(artist -> {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("id", artist.id());
            row.put("name", artist.name());
            row.put("spotifyUrl", artist.url());
            if (artist.imageUrl() != null) {
                row.put("imageUrl", artist.imageUrl());
            }
            return row;
        }).toList();
    }

    @Transactional
    public ApiResponse<Map<String, String>> create(
            String spotifyArtistId,
            String location,
            String country,
            String firstName,
            String reason,
            String website
    ) {
        if (StringUtils.hasText(website)) {
            return ApiResponse.ok(Map.of("id", "", "path", "/want"), "Ask saved. It is in review.");
        }
        SpotifyArtists.Found artist = spotify.artist(spotifyArtistId);
        CityAsk ask = new CityAsk();
        ask.setId(UUID.randomUUID().toString());
        ask.setSpotifyArtistId(artist.id());
        ask.setArtistName(artist.name());
        ask.setSpotifyUrl(artist.url());
        ask.setImageUrl(artist.imageUrl());
        ask.setCity(words(location, "Enter a location."));
        ask.setCountry(words(country, "Enter a country."));
        ask.setReason(reason(reason));
        ask.setCreatedAt(Instant.now());
        asks.save(ask);
        addName(ask.getId(), firstName);
        return ApiResponse.ok(Map.of("id", ask.getId(), "path", "/want/" + ask.getId()),
                "Saved for " + ask.getCity() + ". We will review it and decide if they appear on the lineup.");
    }

    @Transactional
    public Map<String, Object> join(String id, String firstName, String website) {
        if (StringUtils.hasText(website)) {
            return publicView(require(id));
        }
        require(id);
        addName(id, firstName);
        return publicView(require(id));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicView(String id) {
        return publicView(require(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminList() {
        return asks.findAllByOrderByCreatedAtDesc().stream().map(ask -> {
            Map<String, Object> row = publicView(ask);
            row.put("createdAt", ask.getCreatedAt());
            return row;
        }).toList();
    }

    private void addName(String askId, String firstName) {
        CityAskName row = new CityAskName();
        row.setId(UUID.randomUUID().toString());
        row.setAskId(askId);
        row.setFirstName(person(firstName));
        row.setCreatedAt(Instant.now());
        names.save(row);
    }

    private Map<String, Object> publicView(CityAsk ask) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", ask.getId());
        row.put("artistName", ask.getArtistName());
        row.put("imageUrl", ask.getImageUrl());
        row.put("spotifyUrl", ask.getSpotifyUrl());
        row.put("location", ask.getCity());
        row.put("city", ask.getCity());
        row.put("country", ask.getCountry());
        row.put("reason", ask.getReason());
        row.put("names", names.findByAskIdOrderByCreatedAtAsc(ask.getId()).stream().map(CityAskName::getFirstName).toList());
        row.put("voting", false);
        return row;
    }

    private CityAsk require(String id) {
        return asks.findById(id).orElseThrow(() -> new ApiException(404, "That city ask could not be found."));
    }

    private static String words(String value, String message) {
        String text = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (!PLACE.matcher(text).matches()) {
            throw new ApiException(400, message);
        }
        return text;
    }

    private static String reason(String value) {
        String text = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        boolean hasLetter = text.codePoints().anyMatch(Character::isLetter);
        if (text.length() < 8 || text.length() > 400 || !hasLetter) {
            throw new ApiException(400, "Say why you want to see them.");
        }
        return text;
    }

    private static String person(String value) {
        String name = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (!PERSON.matcher(name).matches()) {
            throw new ApiException(400, "Enter a first name.");
        }
        return name;
    }
}
