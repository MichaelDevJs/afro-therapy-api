package com.afrotherapy.waitlist;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> join(@Valid @RequestBody WaitlistRequest request) {
        return respond(waitlistService.join(request));
    }

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<Void>> confirm(@Valid @RequestBody TokenRequest request) {
        return respond(waitlistService.confirm(request.token()));
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<ApiResponse<Void>> unsubscribe(@Valid @RequestBody TokenRequest request) {
        return respond(waitlistService.unsubscribe(request.token()));
    }

    private ResponseEntity<ApiResponse<Void>> respond(ApiResponse<Void> body) {
        return ResponseEntity.status(body.code()).body(body);
    }

    public record TokenRequest(@NotBlank(message = "Token is required") String token) {
    }
}
