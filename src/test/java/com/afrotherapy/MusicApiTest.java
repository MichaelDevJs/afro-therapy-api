package com.afrotherapy;

import com.afrotherapy.music.DjSession;
import com.afrotherapy.music.DjSessionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MusicApiTest {

    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DjSessionRepository sessions;

    @Test
    void deskRequiresASignIn() throws Exception {
        mockMvc.perform(post("/api/v1/admin/music/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(playlist("Hidden", false))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void playlistStaysPrivateUntilItIsPublished() throws Exception {
        String token = login();
        JsonNode saved = data(mockMvc.perform(post("/api/v1/admin/music/playlists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(playlist("West Night", false))))
                .andExpect(status().isOk())
                .andReturn());

        assertFalse(publicTitles("/api/v1/music/playlists").contains("West Night"));

        Map<String, Object> trackLink = playlist("West Night", true);
        trackLink.put("spotifyUrl", "https://open.spotify.com/track/11dFghVXANMlKmJXsNCbNl");
        mockMvc.perform(put("/api/v1/admin/music/playlists/" + saved.get("id").asText())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(trackLink)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/admin/music/playlists/" + saved.get("id").asText() + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        Map<String, Object> ready = playlist("West Night", true);
        ready.put("artists", List.of(Map.of("name", "Ama Keys", "link", "https://example.com/ama")));
        mockMvc.perform(put("/api/v1/admin/music/playlists/" + saved.get("id").asText())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ready)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/music/playlists/" + saved.get("id").asText() + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.spotifyUrl").value("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        assertTrue(publicTitles("/api/v1/music/playlists").contains("West Night"));

        JsonNode community = data(mockMvc.perform(get("/api/v1/music/communities/west-therapy"))
                .andExpect(status().isOk())
                .andReturn());
        assertEquals("Ama Keys", community.get("artists").get(0).get("name").asText());

        mockMvc.perform(post("/api/v1/admin/music/playlists/" + saved.get("id").asText() + "/archive")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        assertFalse(publicTitles("/api/v1/music/playlists").contains("West Night"));

        mockMvc.perform(get("/api/v1/music/communities/not-a-community"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sessionIsPublicOnlyWhenDistributionIsApproved() throws Exception {
        String token = login();
        Map<String, Object> draft = session(41, "PENDING", "PENDING");
        JsonNode saved = data(mockMvc.perform(post("/api/v1/admin/music/sessions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draft)))
                .andExpect(status().isOk())
                .andReturn());

        mockMvc.perform(post("/api/v1/admin/music/sessions/" + saved.get("id").asText() + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        assertFalse(publicTitles("/api/v1/music/sessions").contains("Lagos Room"));

        mockMvc.perform(put("/api/v1/admin/music/sessions/" + saved.get("id").asText())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(session(41, "GRANTED", "CLEARED"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/admin/music/sessions/" + saved.get("id").asText() + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.youtubeUrl").value("https://www.youtube.com/watch?v=abcdefghijk"));

        assertTrue(publicTitles("/api/v1/music/sessions").contains("Lagos Room"));

        DjSession stored = sessions.findBySessionNumber(41).orElseThrow();
        stored.setDjPermission("PENDING");
        sessions.saveAndFlush(stored);
        assertFalse(publicTitles("/api/v1/music/sessions").contains("Lagos Room"));
    }

    @Test
    void imagesAreStoredAndAudioIsRefused() throws Exception {
        String token = login();
        mockMvc.perform(multipart("/api/v1/admin/media")
                        .file(new MockMultipartFile("file", "mix.mp3", "audio/mpeg", new byte[] {'I', 'D', '3', 3, 0, 0}))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        MvcResult uploaded = mockMvc.perform(multipart("/api/v1/admin/media")
                        .file(new MockMultipartFile("file", "cover.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storageName").exists())
                .andReturn();
        String url = objectMapper.readTree(uploaded.getResponse().getContentAsString()).get("data").get("url").asText();

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(result -> assertEquals("image/png", result.getResponse().getContentType()));
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"local-desk\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data").get("token").asText();
    }

    private JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    private java.util.Set<String> publicTitles(String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn();
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        java.util.Set<String> titles = new java.util.LinkedHashSet<>();
        if (data != null) {
            data.forEach(node -> titles.add(node.get("title").asText()));
        }
        return titles;
    }

    private Map<String, Object> playlist(String title, boolean complete) {
        java.util.LinkedHashMap<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("title", title);
        body.put("description", complete ? "Afrobeats for the room." : "");
        body.put("communityId", "west-therapy");
        body.put("spotifyUrl", complete ? "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=tracking" : "");
        body.put("featured", true);
        body.put("artists", List.of());
        return body;
    }

    private Map<String, Object> session(int number, String permission, String rights) {
        java.util.LinkedHashMap<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("sessionNumber", number);
        body.put("title", "Lagos Room");
        body.put("djName", "DJ Ada");
        body.put("djLink", "https://example.com/ada");
        body.put("communityIds", List.of("west-therapy", "south-therapy"));
        body.put("countryCode", "NG");
        body.put("youtubeUrl", "https://youtu.be/abcdefghijk");
        body.put("duration", "1:12:04");
        body.put("tracklist", "Ama Keys - Night Bus");
        body.put("recordedOn", "2026-05-02");
        body.put("publicationDate", "2026-05-20");
        body.put("djPermission", permission);
        body.put("rightsStatus", rights);
        body.put("featured", false);
        return body;
    }
}
