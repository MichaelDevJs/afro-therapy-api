package com.afrotherapy.music;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class MusicViews {

    private MusicViews() {
    }

    public record ProfileView(String id, String name, String role, String link) {
        static ProfileView from(TalentProfile profile) {
            return new ProfileView(profile.getId(), profile.getName(), profile.getRole(), profile.getLink());
        }
    }

    public record PlaylistView(
            String id,
            String title,
            String description,
            String communityId,
            String spotifyUrl,
            String coverStorageName,
            String coverUrl,
            boolean featured,
            String status,
            List<ProfileView> artists,
            Instant publishedAt,
            Instant updatedAt
    ) {
    }

    public record SessionView(
            String id,
            int sessionNumber,
            String title,
            ProfileView dj,
            List<String> communityIds,
            String countryCode,
            String countryName,
            String countryFlag,
            String thumbnailStorageName,
            String thumbnailUrl,
            String youtubeUrl,
            String duration,
            String tracklist,
            LocalDate recordedOn,
            LocalDate publicationDate,
            String djPermission,
            String rightsStatus,
            boolean featured,
            String status,
            Instant publishedAt,
            Instant updatedAt
    ) {
    }

    public record CommunityMusicView(
            String communityId,
            List<PlaylistView> playlists,
            List<SessionView> sessions,
            List<ProfileView> artists,
            List<ProfileView> djs
    ) {
    }
}
