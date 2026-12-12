package com.afrotherapy.screen;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class ScreenRequests {

    private ScreenRequests() {
    }

    public record PlaylistWrite(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 32) String channel
    ) {
    }

    public record PlaylistUpdate(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 32) String channel,
            @NotBlank @Size(max = 16) String status
    ) {
    }

    public record SlideWrite(
            @NotBlank @Size(max = 36) String playlistId,
            @NotBlank @Size(max = 24) String kind,
            @Size(max = 160) String headline,
            @Size(max = 600) String description,
            @Size(max = 200) String overlay,
            @Size(max = 40) String ctaLabel,
            @Size(max = 300) String ctaHref,
            @Size(max = 7) String background,
            @Size(max = 16) String mediaPosition,
            @Min(2000) @Max(120000) Integer durationMs,
            @Size(max = 16) String transition,
            @Size(max = 40) String publishAt,
            @Size(max = 40) String unpublishAt,
            @Size(max = 40) String countdownAt,
            @Size(max = 36) String desktopAssetId,
            @Size(max = 36) String mobileAssetId,
            @Size(max = 36) String stillAssetId,
            Boolean showWordmark,
            Boolean showSymbol,
            @Size(max = 16) String status
    ) {
    }

    public record StatusWrite(@NotBlank @Size(max = 16) String status) {
    }

    public record ReorderWrite(@NotEmpty List<@NotBlank @Size(max = 36) String> slideIds) {
    }
}
