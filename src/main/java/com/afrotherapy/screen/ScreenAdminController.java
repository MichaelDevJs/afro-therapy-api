package com.afrotherapy.screen;

import com.afrotherapy.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/admin/screen")
public class ScreenAdminController {

    private final ScreenService screens;

    public ScreenAdminController(ScreenService screens) {
        this.screens = screens;
    }

    @GetMapping("/playlists")
    public ApiResponse<List<Map<String, Object>>> playlists() {
        return ApiResponse.ok(screens.adminPlaylists(), "OK");
    }

    @GetMapping("/playlists/{id}")
    public ApiResponse<Map<String, Object>> playlist(@PathVariable String id) {
        return ApiResponse.ok(screens.adminPlaylist(id), "OK");
    }

    @PostMapping("/playlists")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody ScreenRequests.PlaylistWrite request) {
        return ApiResponse.ok(screens.createPlaylist(request), "Playlist saved.");
    }

    @PostMapping("/playlists/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable String id, @Valid @RequestBody ScreenRequests.PlaylistUpdate request) {
        return ApiResponse.ok(screens.updatePlaylist(id, request), "Playlist updated.");
    }

    @PostMapping("/playlists/{id}/reorder")
    public ApiResponse<Map<String, Object>> reorder(@PathVariable String id, @Valid @RequestBody ScreenRequests.ReorderWrite request) {
        return ApiResponse.ok(screens.reorder(id, request.slideIds()), "Order saved.");
    }

    @PostMapping("/slides")
    public ApiResponse<Map<String, Object>> createSlide(@Valid @RequestBody ScreenRequests.SlideWrite request) {
        return ApiResponse.ok(screens.saveSlide(null, request), "Slide saved.");
    }

    @PostMapping("/slides/{id}")
    public ApiResponse<Map<String, Object>> updateSlide(@PathVariable String id, @Valid @RequestBody ScreenRequests.SlideWrite request) {
        return ApiResponse.ok(screens.saveSlide(id, request), "Slide saved.");
    }

    @PostMapping("/slides/{id}/status")
    public ApiResponse<Map<String, Object>> slideStatus(@PathVariable String id, @Valid @RequestBody ScreenRequests.StatusWrite request) {
        return ApiResponse.ok(screens.setSlideStatus(id, request.status()), "Slide updated.");
    }

    @PostMapping(value = "/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<MediaAsset> upload(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(screens.store(file), "File saved.");
    }

    @GetMapping("/media/{id}")
    public ResponseEntity<byte[]> media(@PathVariable String id, HttpServletRequest request) {
        ScreenService.Stored file = screens.adminFile(id);
        return ScreenBytes.send(file.bytes(), file.contentType(), request.getHeader("Range"));
    }
}
