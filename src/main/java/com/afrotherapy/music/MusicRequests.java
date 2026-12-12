package com.afrotherapy.music;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class MusicRequests {

    private MusicRequests() {
    }

    public record ProfileInput(
            @Size(max = 120, message = "Name is too long") String name,
            @Size(max = 500, message = "Link is too long") String link
    ) {
    }

    public record PlaylistRequest(
            @NotBlank(message = "Title is required") @Size(max = 160, message = "Title is too long") String title,
            @Size(max = 2000, message = "Description is too long") String description,
            @NotBlank(message = "Choose a musical community") String communityId,
            @Size(max = 500, message = "Spotify link is too long") String spotifyUrl,
            @Size(max = 48, message = "Cover image is invalid") String coverStorageName,
            Boolean featured,
            @Valid @Size(max = 40, message = "Too many featured artists") List<ProfileInput> artists
    ) {
    }

    public record SessionRequest(
            @NotNull(message = "Session number is required") @Min(value = 1, message = "Session number starts at 1") @Max(value = 9999, message = "Session number is too large") Integer sessionNumber,
            @NotBlank(message = "Title is required") @Size(max = 160, message = "Title is too long") String title,
            @NotBlank(message = "DJ name is required") @Size(max = 120, message = "DJ name is too long") String djName,
            @Size(max = 500, message = "DJ link is too long") String djLink,
            @NotEmpty(message = "Choose at least one musical community") @Size(max = 20, message = "Too many communities") List<String> communityIds,
            @Size(max = 2, message = "Choose a country flag from the list") String countryCode,
            @Size(max = 48, message = "Thumbnail is invalid") String thumbnailStorageName,
            @Size(max = 500, message = "YouTube link is too long") String youtubeUrl,
            @Size(max = 16, message = "Duration is too long") String duration,
            @Size(max = 8000, message = "Tracklist is too long") String tracklist,
            LocalDate recordedOn,
            LocalDate publicationDate,
            @Size(max = 16) String djPermission,
            @Size(max = 16) String rightsStatus,
            Boolean featured
    ) {
    }
}
