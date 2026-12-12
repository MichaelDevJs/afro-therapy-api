package com.afrotherapy;

import com.afrotherapy.application.ApplicationRepository;
import com.afrotherapy.application.ProgrammeApplication;
import com.afrotherapy.contact.ContactMessage;
import com.afrotherapy.contact.ContactRepository;
import com.afrotherapy.waitlist.WaitlistRepository;
import com.afrotherapy.waitlist.WaitlistSignup;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PublicApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WaitlistRepository waitlistRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Test
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test
    void waitlistRequiresConsentAndEmail() throws Exception {
        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "not-an-email",
                                "city", "Berlin",
                                "country", "Germany",
                                "consent", false
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.consent").exists());
    }

    @Test
    void waitlistStoresConsentAndRejectsDuplicates() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", "Fan@Example.com",
                "firstName", "Ama",
                "city", "Berlin",
                "country", "Germany",
                "interests", java.util.List.of("West Therapy"),
                "consent", true
        ));

        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true));

        WaitlistSignup stored = waitlistRepository.findFirstByEmailAndStatusNotOrderByCreatedAtDesc("fan@example.com", "UNSUBSCRIBED")
                .orElseThrow();
        assertNotNull(stored.getConsentAt());
        assertEquals("PENDING", stored.getStatus());

        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted());

        assertEquals(1, waitlistRepository.countByEmail("fan@example.com"));

        mockMvc.perform(post("/api/v1/waitlist/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", stored.getConfirmToken()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("You are confirmed. We will write when tickets open."));

        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("You are already on the waitlist."));

        mockMvc.perform(post("/api/v1/waitlist/unsubscribe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", stored.getUnsubscribeToken()))))
                .andExpect(status().isOk());
    }

    @Test
    void honeypotIsNotStored() throws Exception {
        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "bot@example.com",
                                "city", "Berlin",
                                "country", "Germany",
                                "consent", true,
                                "website", "https://spam.example"
                        ))))
                .andExpect(status().isOk());

        assertFalse(waitlistRepository.findFirstByEmailAndStatusNotOrderByCreatedAtDesc("bot@example.com", "NONE").isPresent());
    }

    @Test
    void contactValidatesAndStores() throws Exception {
        mockMvc.perform(post("/api/v1/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Kofi",
                                "email", "kofi@example.com",
                                "category", "NOT_REAL",
                                "subject", "Hello",
                                "message", "A question",
                                "privacyAccepted", true
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Kofi",
                                "email", "kofi@example.com",
                                "organisation", "Studio",
                                "category", "SPONSORSHIPS",
                                "subject", "Partnership",
                                "message", "We would like to talk about Berlin 2027.",
                                "privacyAccepted", true
                        ))))
                .andExpect(status().isAccepted());

        ContactMessage entry = contactRepository.findFirstByEmail("kofi@example.com").orElseThrow();
        assertEquals("SPONSORSHIPS", entry.getCategory());
        assertNotNull(entry.getPrivacyAcceptedAt());
    }

    @Test
    void applicationStoresMusicalCommunity() throws Exception {
        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Ana",
                                "email", "ana@example.com",
                                "applicationType", "DJ",
                                "message", "Baile funk from Rio, based in Berlin.",
                                "communities", List.of("BRASIL THERAPY"),
                                "privacyAccepted", true
                        ))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true));

        ProgrammeApplication stored = applicationRepository.findAll().stream()
                .filter(row -> "ana@example.com".equals(row.getEmail()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of("BRASIL THERAPY"), stored.getCommunities());
    }

    @Test
    void adminDeskListsSubmissions() throws Exception {
        mockMvc.perform(get("/api/v1/admin/waitlist"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "desk@example.com",
                                "city", "Berlin",
                                "country", "Germany",
                                "consent", true
                        ))))
                .andExpect(status().isAccepted());

        MvcResult login = mockMvc.perform(post("/api/v1/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("password", "local-desk"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(login.getResponse().getContentAsString());
        String token = body.path("data").path("token").asText();

        mockMvc.perform(get("/api/v1/admin/waitlist").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.email == 'desk@example.com')]").exists())
                .andExpect(jsonPath("$.data[0].confirmToken").doesNotExist());
    }
}
