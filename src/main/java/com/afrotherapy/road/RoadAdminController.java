package com.afrotherapy.road;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/road")
public class RoadAdminController {

    private final RoadService roadService;

    public RoadAdminController(RoadService roadService) {
        this.roadService = roadService;
    }

    @GetMapping("/campaigns")
    public ApiResponse<List<VoteCampaign>> campaigns() {
        return ApiResponse.ok(roadService.adminCampaigns(), "OK");
    }

    @PostMapping("/campaigns")
    public ApiResponse<VoteCampaign> createCampaign(@Valid @RequestBody RoadRequests.CampaignWrite request) {
        return ApiResponse.ok(roadService.saveCampaign(request), "Campaign saved.");
    }

    @PostMapping("/campaigns/{id}/status")
    public ApiResponse<VoteCampaign> status(@PathVariable String id, @Valid @RequestBody RoadRequests.StatusWrite request) {
        return ApiResponse.ok(roadService.setStatus(id, request.status()), "Campaign updated.");
    }

    @PostMapping("/campaigns/{id}/spend")
    public ApiResponse<AdSpend> spend(@PathVariable String id, @Valid @RequestBody RoadRequests.SpendWrite request) {
        return ApiResponse.ok(roadService.addSpend(id, request), "Spend recorded.");
    }

    @GetMapping("/artists")
    public ApiResponse<List<VoteArtist>> artists(@RequestParam(required = false) String campaignId) {
        return ApiResponse.ok(roadService.adminArtists(campaignId), "OK");
    }

    @PostMapping("/artists")
    public ApiResponse<VoteArtist> addArtist(@Valid @RequestBody RoadRequests.ArtistWrite request) {
        return ApiResponse.ok(roadService.addArtist(request), "Artist saved.");
    }

    @PostMapping("/artists/{id}/status")
    public ApiResponse<VoteArtist> artistStatus(@PathVariable String id, @Valid @RequestBody RoadRequests.StatusWrite request) {
        return ApiResponse.ok(roadService.setArtistStatus(id, request.status()), "Artist updated.");
    }

    @PostMapping("/artists/{id}/presentation")
    public ApiResponse<VoteArtist> presentation(@PathVariable String id, @Valid @RequestBody RoadRequests.ArtistPresentation request) {
        return ApiResponse.ok(roadService.setPresentation(id, request), "Artist updated.");
    }

    @PostMapping("/artists/{id}/delete")
    public ApiResponse<Map<String, String>> deleteArtist(@PathVariable String id) {
        roadService.deleteArtist(id);
        return ApiResponse.ok(Map.of(), "Artist removed.");
    }

    @PostMapping(value = "/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> media(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(roadService.storePortrait(file), "Picture saved.");
    }

    @GetMapping("/bots")
    public ApiResponse<List<XrBot>> bots() {
        return ApiResponse.ok(roadService.adminBots(), "OK");
    }

    @PostMapping("/bots")
    public ApiResponse<XrBot> createBot(@Valid @RequestBody RoadRequests.BotWrite request) {
        return ApiResponse.ok(roadService.saveBot(null, request), "Bot saved.");
    }

    @PostMapping("/bots/{id}")
    public ApiResponse<XrBot> updateBot(@PathVariable String id, @Valid @RequestBody RoadRequests.BotWrite request) {
        return ApiResponse.ok(roadService.saveBot(id, request), "Social proof updated.");
    }

    @PostMapping("/bots/{id}/delete")
    public ApiResponse<Map<String, String>> deleteBot(@PathVariable String id) {
        roadService.deleteBot(id);
        return ApiResponse.ok(Map.of(), "Social proof removed.");
    }

    @GetMapping("/nominations")
    public ApiResponse<List<VoteArtist>> nominations(@RequestParam(required = false) String campaignId) {
        List<VoteArtist> rows = roadService.adminArtists(campaignId).stream()
                .filter(artist -> VoteArtist.NOMINATED.equals(artist.getStatus()))
                .toList();
        return ApiResponse.ok(rows, "OK");
    }

    @GetMapping("/leaderboard")
    public ApiResponse<List<Map<String, Object>>> leaderboard(@RequestParam(required = false) String campaignId) {
        return ApiResponse.ok(roadService.adminLeaderboard(campaignId), "OK");
    }

    @GetMapping("/products")
    public ApiResponse<List<WristbandProduct>> products() {
        return ApiResponse.ok(roadService.allProducts(), "OK");
    }

    @GetMapping("/inventory")
    public ApiResponse<List<WristbandProduct>> inventory() {
        return products();
    }

    @PostMapping("/products")
    public ApiResponse<WristbandProduct> createProduct(@Valid @RequestBody RoadRequests.ProductWrite request) {
        return ApiResponse.ok(roadService.saveProduct(null, request), "Product saved.");
    }

    @PostMapping("/products/{id}")
    public ApiResponse<WristbandProduct> updateProduct(@PathVariable String id, @Valid @RequestBody RoadRequests.ProductWrite request) {
        return ApiResponse.ok(roadService.saveProduct(id, request), "Product saved.");
    }

    @PostMapping("/products/{id}/stock")
    public ApiResponse<WristbandProduct> stock(@PathVariable String id, @Valid @RequestBody RoadRequests.StockWrite request) {
        return ApiResponse.ok(roadService.setStock(id, request.stock()), "Stock updated.");
    }

    @GetMapping("/orders")
    public ApiResponse<List<Map<String, Object>>> orders() {
        return ApiResponse.ok(roadService.adminOrders(), "OK");
    }

    @PostMapping("/orders/{id}/refund")
    public ApiResponse<Map<String, Object>> refund(@PathVariable String id, @Valid @RequestBody RoadRequests.RefundWrite request) {
        return ApiResponse.ok(roadService.refund(id, request), "Refund recorded.");
    }

    @GetMapping("/referrals")
    public ApiResponse<Map<String, Object>> referrals(@RequestParam(required = false) String campaignId) {
        return ApiResponse.ok(roadService.referrals(campaignId), "OK");
    }

    @GetMapping("/insights")
    public ApiResponse<Map<String, Object>> insights(@RequestParam(required = false) String campaignId) {
        return ApiResponse.ok(roadService.insights(campaignId), "OK");
    }

    @GetMapping(value = "/reports.csv", produces = "text/csv")
    public ResponseEntity<String> csv(@RequestParam(required = false) String campaignId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=road-to-2027.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(roadService.reportCsv(campaignId));
    }
}
