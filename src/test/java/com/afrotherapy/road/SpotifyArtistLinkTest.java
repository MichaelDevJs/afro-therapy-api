package com.afrotherapy.road;

import com.afrotherapy.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpotifyArtistLinkTest {

    @Test
    void artistLinksAreAcceptedAndOtherSpotifyLinksAreNot() {
        assertEquals("0123456789012345678901", SpotifyArtistLink.id("https://open.spotify.com/artist/0123456789012345678901"));
        assertEquals("0123456789012345678901", SpotifyArtistLink.id("https://open.spotify.com/intl-de/artist/0123456789012345678901?si=abc"));
        assertThrows(ApiException.class, () -> SpotifyArtistLink.id("https://open.spotify.com/playlist/0123456789012345678901"));
        assertThrows(ApiException.class, () -> SpotifyArtistLink.id("https://open.spotify.com/track/0123456789012345678901"));
    }
}
