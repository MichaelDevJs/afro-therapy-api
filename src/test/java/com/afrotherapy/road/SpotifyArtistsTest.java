package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.config.AfroTherapyProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpotifyArtistsTest {

    @Test
    void searchWithoutASpotifyAppDoesNotCallSpotify() {
        SpotifyArtists artists = new SpotifyArtists(new ObjectMapper(), new AfroTherapyProperties(
                null, null, null, null, null, null, null, null, null, null
        ));
        ApiException error = assertThrows(ApiException.class, () -> artists.search("Asake"));
        assertEquals(503, error.getStatus());
    }
}
