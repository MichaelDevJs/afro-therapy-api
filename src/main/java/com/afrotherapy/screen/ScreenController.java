package com.afrotherapy.screen;

import com.afrotherapy.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/screen")
public class ScreenController {

    private final ScreenService screens;

    public ScreenController(ScreenService screens) {
        this.screens = screens;
    }

    @GetMapping("/{channel}")
    public ApiResponse<Map<String, Object>> channel(@PathVariable String channel) {
        return ApiResponse.ok(screens.publicChannel(channel), "OK");
    }

    @GetMapping("/media/{id}")
    public ResponseEntity<byte[]> media(@PathVariable String id, HttpServletRequest request) {
        ScreenService.Stored file = screens.publicFile(id);
        return ScreenBytes.send(file.bytes(), file.contentType(), request.getHeader("Range"));
    }
}
