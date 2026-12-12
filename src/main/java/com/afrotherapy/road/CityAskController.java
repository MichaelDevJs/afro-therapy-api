package com.afrotherapy.road;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/road/asks")
public class CityAskController {

    private final CityAskService asks;

    public CityAskController(CityAskService asks) {
        this.asks = asks;
    }

    @GetMapping("/search")
    public ApiResponse<List<Map<String, String>>> search(@RequestParam("q") String query) {
        return ApiResponse.ok(asks.search(query), "OK");
    }

    @PostMapping
    public ApiResponse<Map<String, String>> create(@Valid @RequestBody CreateRequest request) {
        return asks.create(
                request.spotifyArtistId(),
                request.location(),
                request.country(),
                request.firstName(),
                request.reason(),
                request.website()
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> one(@PathVariable String id) {
        return ApiResponse.ok(asks.publicView(id), "OK");
    }

    @PostMapping("/{id}/names")
    public ApiResponse<Map<String, Object>> join(@PathVariable String id, @Valid @RequestBody JoinRequest request) {
        return ApiResponse.ok(asks.join(id, request.firstName(), request.website()), "Your name is on this ask. The lineup is still in review.");
    }

    public record CreateRequest(
            @NotBlank(message = "Choose an artist from the Spotify search.")
            @Size(min = 22, max = 22, message = "Choose an artist from the Spotify search.")
            String spotifyArtistId,
            @NotBlank(message = "Enter a location.") @Size(max = 80) String location,
            @NotBlank(message = "Enter a country.") @Size(max = 80) String country,
            @NotBlank(message = "Enter a first name.") @Size(max = 40) String firstName,
            @NotBlank(message = "Say why you want to see them.") @Size(max = 400) String reason,
            @Size(max = 200) String website
    ) {
    }

    public record JoinRequest(
            @NotBlank @Size(max = 40) String firstName,
            @Size(max = 200) String website
    ) {
    }
}
