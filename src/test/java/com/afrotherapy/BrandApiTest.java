package com.afrotherapy;

import com.afrotherapy.application.ApplicationRepository;
import com.afrotherapy.brand.BrandAssetRepository;
import com.afrotherapy.brand.BrandRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BrandApiTest {

    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private BrandAssetRepository assetRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @BeforeEach
    void clean() throws Exception {
        assetRepository.deleteAll();
        brandRepository.deleteAll();
        Path root = Path.of("target/test-brands");
        if (Files.exists(root)) {
            try (var walk = Files.walk(root)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                        // The next test recreates the folder if a file is still open.
                    }
                });
            }
        }
    }

    @Test
    void applicationStaysOffThePublicSiteUntilItIsPublished() throws Exception {
        long sponsorsBefore = applicationRepository.count();

        mockMvc.perform(multipart("/api/v1/brands/applications")
                        .file(image("logo", "logo.png"))
                        .file(image("products", "soap.png"))
                        .param("brandName", "Palm Room")
                        .param("founderName", "Ama Mensah")
                        .param("email", "ama@palmroom.example")
                        .param("city", "Berlin")
                        .param("country", "Germany")
                        .param("category", "BEAUTY")
                        .param("websiteUrl", "https://palmroom.example")
                        .param("description", "Small-batch shea products made for festival weekends.")
                        .param("participationType", "PHYSICAL_SHOWCASE")
                        .param("attendance", "YES")
                        .param("blackOwnedDeclared", "false")
                        .param("displayPermission", "true")
                        .param("privacyAccepted", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.blackOwnedDeclared").exists());

        mockMvc.perform(multipart("/api/v1/brands/applications")
                        .file(image("logo", "logo.png"))
                        .file(image("products", "soap.png"))
                        .param("companySite", "https://spam.example")
                        .param("brandName", "Palm Room")
                        .param("founderName", "Ama Mensah")
                        .param("email", "ama@palmroom.example")
                        .param("city", "Berlin")
                        .param("country", "Germany")
                        .param("category", "BEAUTY")
                        .param("description", "Small-batch shea products made for festival weekends.")
                        .param("participationType", "PHYSICAL_SHOWCASE")
                        .param("attendance", "YES")
                        .param("blackOwnedDeclared", "true")
                        .param("displayPermission", "true")
                        .param("privacyAccepted", "true"))
                .andExpect(status().isAccepted());
        assertEquals(0, brandRepository.count());

        MvcResult created = mockMvc.perform(multipart("/api/v1/brands/applications")
                        .file(image("logo", "logo.png"))
                        .file(image("products", "soap.png"))
                        .param("brandName", "Palm Room")
                        .param("founderName", "Ama Mensah")
                        .param("email", "Ama@PalmRoom.example")
                        .param("city", "Berlin")
                        .param("country", "Germany")
                        .param("category", "BEAUTY")
                        .param("websiteUrl", "https://palmroom.example")
                        .param("description", "Small-batch shea products made for festival weekends.")
                        .param("participationType", "COMMERCIAL_PARTNERSHIP")
                        .param("attendance", "YES")
                        .param("blackOwnedDeclared", "true")
                        .param("displayPermission", "true")
                        .param("privacyAccepted", "true"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("paid sponsor")))
                .andReturn();
        assertEquals(sponsorsBefore, applicationRepository.count());
        assertEquals(1, brandRepository.count());
        assertFalse(created.getResponse().getContentAsString().contains("ama@palmroom.example"));

        mockMvc.perform(get("/api/v1/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        String token = login();
        mockMvc.perform(get("/api/v1/admin/brands").param("city", "Berlin").param("category", "BEAUTY"))
                .andExpect(status().isUnauthorized());

        JsonNode list = objectMapper.readTree(mockMvc.perform(get("/api/v1/admin/brands")
                        .header("Authorization", "Bearer " + token)
                        .param("city", "Berlin")
                        .param("country", "Germany")
                        .param("category", "BEAUTY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].email").value("ama@palmroom.example"))
                .andExpect(jsonPath("$.data[0].paidSponsor").value(false))
                .andExpect(jsonPath("$.data[0].status").value("PENDING_REVIEW"))
                .andReturn().getResponse().getContentAsString());
        String id = list.path("data").path(0).path("id").asText();

        Map<String, Object> update = new LinkedHashMap<>();
        update.put("brandName", "Palm Room");
        update.put("founderName", "Ama Mensah");
        update.put("email", "ama@palmroom.example");
        update.put("city", "Berlin");
        update.put("country", "Germany");
        update.put("category", "BEAUTY");
        update.put("websiteUrl", "https://palmroom.example");
        update.put("description", "Small-batch shea products made for festival weekends.");
        update.put("participationType", "COMMERCIAL_PARTNERSHIP");
        update.put("attendance", "YES");
        update.put("blackOwnedDeclared", true);
        update.put("displayPermission", true);
        update.put("privacyAccepted", true);
        update.put("status", "COMMERCIAL_PARTNER");
        update.put("published", true);
        update.put("exhibitionSpot", "Screen 2");
        update.put("eventIds", java.util.List.of("at-2027-berlin"));
        mockMvc.perform(patch("/api/v1/admin/brands/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.published").value(true))
                .andExpect(jsonPath("$.data.paidSponsor").value(false))
                .andExpect(jsonPath("$.data.exhibitionSpot").value("Screen 2"));

        mockMvc.perform(get("/api/v1/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].brandName").value("Palm Room"))
                .andExpect(jsonPath("$.data[0].paidSponsor").value(false))
                .andExpect(jsonPath("$.data[0].email").doesNotExist())
                .andExpect(jsonPath("$.data[0].eventIds[0]").value("at-2027-berlin"));

        String assetId = list.path("data").path(0).path("assets").path(0).path("id").asText();
        mockMvc.perform(get("/api/v1/brands/" + id + "/assets/" + assetId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));

        byte[] zip = mockMvc.perform(get("/api/v1/admin/brands/export")
                        .header("Authorization", "Bearer " + token)
                        .param("eventId", "at-2027-berlin"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andReturn().getResponse().getContentAsByteArray();
        boolean sawManifest = false;
        boolean sawImage = false;
        try (ZipInputStream archive = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                if ("manifest.json".equals(entry.getName())) {
                    sawManifest = true;
                    String manifest = new String(archive.readAllBytes());
                    assertTrue(manifest.contains("\"paidSponsor\" : false"));
                    assertTrue(manifest.contains("not classified as paid sponsors") || manifest.contains("None of these brands are classified as paid sponsors."));
                }
                if (entry.getName().endsWith(".png")) {
                    sawImage = true;
                }
            }
        }
        assertTrue(sawManifest);
        assertTrue(sawImage);

        update.put("status", "DECLINED");
        update.put("published", true);
        mockMvc.perform(patch("/api/v1/admin/brands/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isBadRequest());

        update.put("published", false);
        mockMvc.perform(patch("/api/v1/admin/brands/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.published").value(false));

        mockMvc.perform(get("/api/v1/brands"))
                .andExpect(jsonPath("$.data").isEmpty());
        assertEquals(sponsorsBefore, applicationRepository.count());
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("password", "local-desk"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private MockMultipartFile image(String name, String filename) {
        return new MockMultipartFile(name, filename, "image/png", PNG);
    }
}
