package com.afrotherapy.music;

import com.afrotherapy.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/music")
public class MusicController {

    private final MusicService music;

    public MusicController(MusicService music) {
        this.music = music;
    }

    @GetMapping("/playlists")
    public ApiResponse<List<MusicViews.PlaylistView>> playlists() {
        return ApiResponse.ok(music.publicPlaylists(), "OK");
    }

    @GetMapping("/sessions")
    public ApiResponse<List<MusicViews.SessionView>> sessions() {
        return ApiResponse.ok(music.publicSessions(), "OK");
    }

    @GetMapping("/communities/{communityId}")
    public ApiResponse<MusicViews.CommunityMusicView> community(@PathVariable String communityId) {
        return ApiResponse.ok(music.community(communityId), "OK");
    }
}
