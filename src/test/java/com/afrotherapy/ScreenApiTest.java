package com.afrotherapy;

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
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ScreenApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishedSlidesArePublicAndDraftMediaStaysHidden() throws Exception {
        mockMvc.perform(get("/api/v1/screen/WEBSITE_HERO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slides").isEmpty());

        mockMvc.perform(post("/api/v1/admin/screen/playlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Night", "channel", "WEBSITE_HERO"))))
                .andExpect(status().isUnauthorized());

        String token = adminToken();
        String playlistId = json(mockMvc.perform(post("/api/v1/admin/screen/playlists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Homepage", "channel", "WEBSITE_HERO"))))
                .andExpect(status().isOk())
                .andReturn()).path("data").path("id").asText();

        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        MockMultipartFile file = new MockMultipartFile("file", "mark.png", "image/png", png);
        String assetId = json(mockMvc.perform(multipart("/api/v1/admin/screen/media").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/screen/media/" + assetId))
                .andExpect(status().isNotFound());

        String slideId = json(mockMvc.perform(post("/api/v1/admin/screen/slides")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "playlistId", playlistId,
                                "kind", "ANNOUNCEMENT",
                                "headline", "XFRORAVE +",
                                "desktopAssetId", assetId,
                                "status", "DRAFT"
                        ))))
                .andExpect(status().isOk())
                .andReturn()).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/screen/WEBSITE_HERO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slides").isEmpty());

        mockMvc.perform(post("/api/v1/admin/screen/slides/" + slideId + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PUBLISHED"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/admin/screen/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Homepage",
                                "channel", "WEBSITE_HERO",
                                "status", "PUBLISHED"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/screen/WEBSITE_HERO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slides[0].headline").value("XFRORAVE +"))
                .andExpect(jsonPath("$.data.slides[0].desktop.url").value("/api/v1/screen/media/" + assetId));
        mockMvc.perform(get("/api/v1/screen/media/" + assetId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/screen/NOT_A_SCREEN"))
                .andExpect(status().isNotFound());
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String adminToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("password", "local-desk"))))
                .andExpect(status().isOk())
                .andReturn();
        return json(login).path("data").path("token").asText();
    }
}
