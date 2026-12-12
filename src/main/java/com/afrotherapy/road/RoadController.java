package com.afrotherapy.road;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/road")
public class RoadController {

    private final RoadService roadService;

    public RoadController(RoadService roadService) {
        this.roadService = roadService;
    }

    @GetMapping("/campaign")
    public ApiResponse<Map<String, Object>> campaign() {
        return ApiResponse.ok(roadService.publicCampaign(), "OK");
    }

    @GetMapping("/leaderboard")
    public ApiResponse<List<Map<String, Object>>> leaderboard() {
        return ApiResponse.ok(roadService.publicLeaderboard(), "OK");
    }

    @GetMapping("/featured")
    public ApiResponse<Map<String, Object>> featured() {
        return ApiResponse.ok(roadService.publicFeatured(), "OK");
    }

    @GetMapping("/bots")
    public ApiResponse<List<Map<String, Object>>> bots() {
        return ApiResponse.ok(roadService.publicBots(), "OK");
    }

    @GetMapping("/media/{id}")
    public ResponseEntity<byte[]> media(@PathVariable String id) {
        RoadService.Stored file = roadService.portrait(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).body(file.bytes());
    }

    @GetMapping("/communities/{slug}")
    public ApiResponse<List<Map<String, Object>>> community(@PathVariable String slug) {
        return ApiResponse.ok(roadService.publicArtists(slug), "OK");
    }

    @GetMapping("/artists/{slug}")
    public ApiResponse<Map<String, Object>> artist(@PathVariable String slug) {
        return ApiResponse.ok(roadService.publicArtist(slug), "OK");
    }

    @PostMapping("/votes")
    public ApiResponse<Map<String, String>> vote(@Valid @RequestBody RoadRequests.VoteRequest request) {
        return roadService.castVote(request);
    }

    @PostMapping("/votes/confirm")
    public ApiResponse<Map<String, String>> confirm(@Valid @RequestBody RoadRequests.ConfirmRequest request) {
        return roadService.confirmVote(request.token());
    }

    @PostMapping("/nominations")
    public ApiResponse<Void> nominate(@Valid @RequestBody RoadRequests.NominationRequest request) {
        return roadService.nominate(request);
    }

    @PostMapping("/shares")
    public ApiResponse<Void> share(@Valid @RequestBody RoadRequests.ShareRequest request) {
        return roadService.share(request);
    }
}
