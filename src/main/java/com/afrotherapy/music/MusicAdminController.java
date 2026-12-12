package com.afrotherapy.music;

import com.afrotherapy.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/music")
public class MusicAdminController {

    private final MusicService music;

    public MusicAdminController(MusicService music) {
        this.music = music;
    }

    @GetMapping("/playlists")
    public ApiResponse<List<MusicViews.PlaylistView>> playlists() {
        return ApiResponse.ok(music.adminPlaylists(), "OK");
    }

    @PostMapping("/playlists")
    public ApiResponse<MusicViews.PlaylistView> createPlaylist(@Valid @RequestBody MusicRequests.PlaylistRequest request) {
        return ApiResponse.ok(music.createPlaylist(request), "Playlist saved.");
    }

    @PutMapping("/playlists/{id}")
    public ApiResponse<MusicViews.PlaylistView> updatePlaylist(
            @PathVariable String id,
            @Valid @RequestBody MusicRequests.PlaylistRequest request
    ) {
        return ApiResponse.ok(music.updatePlaylist(id, request), "Playlist saved.");
    }

    @PostMapping("/playlists/{id}/publish")
    public ApiResponse<MusicViews.PlaylistView> publishPlaylist(@PathVariable String id) {
        return ApiResponse.ok(music.publishPlaylist(id), "Playlist published.");
    }

    @PostMapping("/playlists/{id}/unpublish")
    public ApiResponse<MusicViews.PlaylistView> unpublishPlaylist(@PathVariable String id) {
        return ApiResponse.ok(music.unpublishPlaylist(id), "Playlist unpublished.");
    }

    @PostMapping("/playlists/{id}/archive")
    public ApiResponse<MusicViews.PlaylistView> archivePlaylist(@PathVariable String id) {
        return ApiResponse.ok(music.archivePlaylist(id), "Playlist archived.");
    }

    @PostMapping("/playlists/{id}/restore")
    public ApiResponse<MusicViews.PlaylistView> restorePlaylist(@PathVariable String id) {
        return ApiResponse.ok(music.restorePlaylist(id), "Playlist restored to draft.");
    }

    @GetMapping("/sessions")
    public ApiResponse<List<MusicViews.SessionView>> sessions() {
        return ApiResponse.ok(music.adminSessions(), "OK");
    }

    @PostMapping("/sessions")
    public ApiResponse<MusicViews.SessionView> createSession(@Valid @RequestBody MusicRequests.SessionRequest request) {
        return ApiResponse.ok(music.createSession(request), "DJ session saved.");
    }

    @PutMapping("/sessions/{id}")
    public ApiResponse<MusicViews.SessionView> updateSession(
            @PathVariable String id,
            @Valid @RequestBody MusicRequests.SessionRequest request
    ) {
        return ApiResponse.ok(music.updateSession(id, request), "DJ session saved.");
    }

    @PostMapping("/sessions/{id}/publish")
    public ApiResponse<MusicViews.SessionView> publishSession(@PathVariable String id) {
        return ApiResponse.ok(music.publishSession(id), "DJ session published.");
    }

    @PostMapping("/sessions/{id}/unpublish")
    public ApiResponse<MusicViews.SessionView> unpublishSession(@PathVariable String id) {
        return ApiResponse.ok(music.unpublishSession(id), "DJ session unpublished.");
    }

    @PostMapping("/sessions/{id}/archive")
    public ApiResponse<MusicViews.SessionView> archiveSession(@PathVariable String id) {
        return ApiResponse.ok(music.archiveSession(id), "DJ session archived.");
    }

    @PostMapping("/sessions/{id}/restore")
    public ApiResponse<MusicViews.SessionView> restoreSession(@PathVariable String id) {
        return ApiResponse.ok(music.restoreSession(id), "DJ session restored to draft.");
    }

    @GetMapping("/profiles")
    public ApiResponse<List<MusicViews.ProfileView>> profiles() {
        return ApiResponse.ok(music.profiles(), "OK");
    }
}
