package com.afrotherapy;

import com.afrotherapy.road.Voter;
import com.afrotherapy.road.VoterRepository;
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

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoadApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VoterRepository voters;

    @Test
    void votesCountOnlyAfterEmailConfirmationAndCanBeChanged() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/api/v1/admin/road/campaigns/road-to-2027/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PUBLISHED"))))
                .andExpect(status().isOk());

        String first = createArtist(token, "Ama Vote", "brasil-therapy");
        String second = createArtist(token, "Kofi Vote", "brasil-therapy");

        mockMvc.perform(post("/api/v1/road/votes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "voter@example.com",
                                "artistSlug", first,
                                "communityId", "brasil-therapy",
                                "country", "Germany",
                                "marketingConsent", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not configured")));

        mockMvc.perform(get("/api/v1/road/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.slug == '" + first + "')].votes").value(0));

        Voter voter = voters.findByEmail("voter@example.com").orElseThrow();
        assertFalse(voter.isEmailVerified());
        assertFalse(voter.isMarketingConsent());

        mockMvc.perform(post("/api/v1/road/votes/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", voter.getConfirmToken()))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/road/votes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "voter@example.com",
                                "artistSlug", second,
                                "communityId", "brasil-therapy",
                                "marketingConsent", false
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Kofi Vote")));

        mockMvc.perform(get("/api/v1/road/leaderboard"))
                .andExpect(jsonPath("$.data[?(@.slug == '" + second + "')].votes").value(1))
                .andExpect(jsonPath("$.data[?(@.slug == '" + first + "')].votes").value(0));

        mockMvc.perform(post("/api/v1/road/nominations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Unlisted Artist",
                                "communityId", "brasil-therapy",
                                "email", "nominator@example.com",
                                "note", "Please review"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("not on the public list")));

        mockMvc.perform(get("/api/v1/road/communities/brasil-therapy"))
                .andExpect(jsonPath("$.data[?(@.name == 'Unlisted Artist')]").doesNotExist());
    }

    @Test
    void featuredGoalUsesOnlyCountedVotes() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/api/v1/admin/road/campaigns/road-to-2027/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PUBLISHED"))))
                .andExpect(status().isOk());

        MvcResult created = mockMvc.perform(post("/api/v1/admin/road/artists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "campaignId", "road-to-2027",
                                "name", "Goal Check",
                                "communityId", "west-therapy"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String artistId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();
        String slug = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("slug").asText();

        mockMvc.perform(post("/api/v1/admin/road/artists/" + artistId + "/presentation")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "voteGoal", 1,
                                "countryCode", "NG",
                                "city", "Berlin",
                                "featured", true
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/road/votes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "goal@example.com",
                                "artistSlug", slug,
                                "communityId", "west-therapy",
                                "marketingConsent", false
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].votes").value(0))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].goalReached").value(false))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].countryCode").value("NG"))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].city").value("Berlin"));

        Voter voter = voters.findByEmail("goal@example.com").orElseThrow();
        mockMvc.perform(post("/api/v1/road/votes/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", voter.getConfirmToken()))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].votes").value(1))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].goalReached").value(true));
    }

    @Test
    void featuredArtistsShowBeforeVotingOpensAndBotsHaveNoProfile() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/api/v1/admin/road/campaigns/road-to-2027/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DRAFT"))))
                .andExpect(status().isOk());

        MvcResult created = mockMvc.perform(post("/api/v1/admin/road/artists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "campaignId", "road-to-2027",
                                "name", "Homepage Face",
                                "communityId", "west-therapy",
                                "featured", true,
                                "voteGoal", 1,
                                "shownVotes", 40
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String artistId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();
        String slug = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("slug").asText();

        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        String imageUrl = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/admin/road/media")
                        .file(new MockMultipartFile("file", "face.png", "image/png", png))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).path("data").path("url").asText();

        mockMvc.perform(post("/api/v1/admin/road/artists/" + artistId + "/presentation")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "voteGoal", 1,
                                "featured", true,
                                "shownVotes", 40,
                                "imageUrl", imageUrl
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.open").value(true))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].votes").value(40))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].goalReached").value(true))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].imageUrl").value(imageUrl));
        mockMvc.perform(get(imageUrl)).andExpect(status().isOk());

        MvcResult botResult = mockMvc.perform(post("/api/v1/admin/road/bots")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Amina",
                                "imageUrl", imageUrl,
                                "active", true
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String botId = objectMapper.readTree(botResult.getResponse().getContentAsString()).path("data").path("id").asText();

        String bots = mockMvc.perform(get("/api/v1/road/bots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.name == 'Amina')].imageUrl").value(imageUrl))
                .andReturn().getResponse().getContentAsString();
        assertFalse(bots.contains("email"));
        assertFalse(bots.contains("profile"));

        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].faces[*].name", not(hasItem("Amina"))));

        mockMvc.perform(post("/api/v1/admin/road/bots/" + botId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Amina",
                                "imageUrl", imageUrl,
                                "active", true,
                                "artistIds", List.of(artistId)
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')].faces[*].name", hasItem("Amina")));

        mockMvc.perform(post("/api/v1/admin/road/campaigns/road-to-2027/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "PAUSED"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(jsonPath("$.data.open").value(false));
        mockMvc.perform(post("/api/v1/admin/road/campaigns/road-to-2027/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "DRAFT"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/road/artists/" + artistId + "/delete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/road/featured"))
                .andExpect(jsonPath("$.data.artists[?(@.slug == '" + slug + "')]").doesNotExist());
    }

    @Test
    void publicCatalogueHidesCostsAndComingSoonIsNotPurchasable() throws Exception {
        String token = adminToken();
        java.util.Map<String, Object> product = new java.util.LinkedHashMap<>();
        product.put("name", "West Identity");
        product.put("communityId", "west-therapy");
        product.put("priceCents", 2800);
        product.put("currency", "EUR");
        product.put("stock", 20);
        product.put("active", true);
        product.put("publication", "PUBLISHED");
        product.put("availability", "COMING_SOON");
        product.put("collection", "SOUND_IDENTITY");
        product.put("manufacturingCostCents", 450);
        product.put("supplier", "Unpublished Mill");
        product.put("featured", true);
        product.put("colours", "Charcoal, Cream");
        product.put("sizes", "One size");
        mockMvc.perform(post("/api/v1/admin/road/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(product)))
                .andExpect(status().isOk());

        MvcResult catalogue = mockMvc.perform(get("/api/v1/shop/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.name == 'West Identity')].availability").value("COMING_SOON"))
                .andExpect(jsonPath("$.data[?(@.name == 'West Identity')].purchasable").value(false))
                .andExpect(jsonPath("$.data[?(@.name == 'West Identity')].collection").value("SOUND_IDENTITY"))
                .andReturn();
        String body = catalogue.getResponse().getContentAsString();
        assertFalse(body.contains("manufacturingCostCents"));
        assertFalse(body.contains("Unpublished Mill"));
    }

    @Test
    void hostedCheckoutIsRefusedWhenUnconfiguredAndReportHidesEmails() throws Exception {
        mockMvc.perform(post("/api/v1/shop/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "buyer@example.com",
                                "shipName", "Ama",
                                "line1", "Street 1",
                                "city", "Berlin",
                                "postalCode", "10115",
                                "country", "Germany",
                                "lines", java.util.List.of(Map.of("slug", "missing", "quantity", 1))
                        ))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("No payment was taken")));

        String token = adminToken();
        MvcResult report = mockMvc.perform(get("/api/v1/admin/road/reports.csv")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String csv = report.getResponse().getContentAsString();
        assertTrue(csv.contains("Verified registrations"));
        assertFalse(csv.contains("@"));
    }

    @Test
    void artistHandlesBecomeProfileLinks() throws Exception {
        String token = adminToken();
        MvcResult created = mockMvc.perform(post("/api/v1/admin/road/artists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "campaignId", "road-to-2027",
                                "name", "Handle Artist",
                                "communityId", "west-therapy",
                                "voteGoal", 100,
                                "instagramUrl", "@handleartist",
                                "spotifyUrl", "https://open.spotify.com/artist/3wcj11K77LjEY1PkEazffa",
                                "youtubeUrl", "HandleArtist",
                                "xUrl", "https://twitter.com/handleartist"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String slug = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("slug").asText();
        String artistId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/road/artists/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.links[?(@.label == 'IG')].url").value("https://instagram.com/handleartist"))
                .andExpect(jsonPath("$.data.links[?(@.label == 'Spotify')].url").value("https://open.spotify.com/artist/3wcj11K77LjEY1PkEazffa"))
                .andExpect(jsonPath("$.data.links[?(@.label == 'YouTube')].url").value("https://youtube.com/@HandleArtist"))
                .andExpect(jsonPath("$.data.links[?(@.label == 'X')].url").value("https://x.com/handleartist"))
                .andExpect(jsonPath("$.data.voteGoal").value(100));

        mockMvc.perform(post("/api/v1/admin/road/artists/" + artistId + "/presentation")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "voteGoal", 100,
                                "spotifyUrl", "not a link"
                        ))))
                .andExpect(status().isBadRequest());
    }

    private String createArtist(String token, String name, String communityId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/admin/road/artists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "campaignId", "road-to-2027",
                                "name", name,
                                "communityId", communityId
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.path("data").path("slug").asText();
    }

    private String adminToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("password", "local-desk"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString()).path("data").path("token").asText();
    }
}
