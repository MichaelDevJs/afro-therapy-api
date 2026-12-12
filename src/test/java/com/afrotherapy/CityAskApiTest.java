package com.afrotherapy;

import com.afrotherapy.road.SpotifyArtists;
import com.afrotherapy.road.VoteArtistRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CityAskApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VoteArtistRepository artists;

    @MockitoBean
    private SpotifyArtists spotify;

    @Test
    void aCityAskIsShareableAndIsNotAddedToVoting() throws Exception {
        when(spotify.artist(anyString())).thenReturn(new SpotifyArtists.Found(
                "0123456789012345678901",
                "City Only",
                "https://open.spotify.com/artist/0123456789012345678901",
                null
        ));
        long before = artists.count();

        String body = mockMvc.perform(post("/api/v1/road/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "spotifyArtistId", "0123456789012345678901",
                                "location", "Weimar",
                                "country", "Germany",
                                "firstName", "Lina",
                                "reason", "They have never played a small city like ours."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.path").exists())
                .andReturn().getResponse().getContentAsString();
        String askId = objectMapper.readTree(body).path("data").path("id").asText();

        mockMvc.perform(post("/api/v1/road/asks/" + askId + "/names")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("firstName", "Jonas"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/road/asks/" + askId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.artistName").value("City Only"))
                .andExpect(jsonPath("$.data.location").value("Weimar"))
                .andExpect(jsonPath("$.data.country").value("Germany"))
                .andExpect(jsonPath("$.data.reason").value("They have never played a small city like ours."))
                .andExpect(jsonPath("$.data.voting").value(false))
                .andExpect(jsonPath("$.data.names[0]").value("Lina"))
                .andExpect(jsonPath("$.data.names[1]").value("Jonas"));

        org.junit.jupiter.api.Assertions.assertEquals(before, artists.count());
    }

    @Test
    void searchReturnsSpotifyArtistsAndAShortQueryIsRefused() throws Exception {
        when(spotify.search(anyString())).thenReturn(List.of(new SpotifyArtists.Found(
                "0123456789012345678901",
                "City Only",
                "https://open.spotify.com/artist/0123456789012345678901",
                null
        )));

        mockMvc.perform(get("/api/v1/road/asks/search").param("q", "ci"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("City Only"))
                .andExpect(jsonPath("$.data[0].id").value("0123456789012345678901"));

        mockMvc.perform(get("/api/v1/road/asks/search").param("q", "a"))
                .andExpect(status().isBadRequest());
    }
}
