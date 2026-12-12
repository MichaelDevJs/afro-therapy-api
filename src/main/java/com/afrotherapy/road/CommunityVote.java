package com.afrotherapy.road;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "community_votes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_vote_once", columnNames = {"campaign_id", "voter_id", "community_id"})
}, indexes = {
        @Index(name = "idx_vote_artist", columnList = "artist_id")
})
public class CommunityVote {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String campaignId;

    @Column(nullable = false, length = 36)
    private String voterId;

    @Column(nullable = false, length = 48)
    private String communityId;

    @Column(nullable = false, length = 36)
    private String artistId;

    @Column(nullable = false)
    private boolean counted;

    @Column(nullable = false)
    private Instant updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(String campaignId) {
        this.campaignId = campaignId;
    }

    public String getVoterId() {
        return voterId;
    }

    public void setVoterId(String voterId) {
        this.voterId = voterId;
    }

    public String getCommunityId() {
        return communityId;
    }

    public void setCommunityId(String communityId) {
        this.communityId = communityId;
    }

    public String getArtistId() {
        return artistId;
    }

    public void setArtistId(String artistId) {
        this.artistId = artistId;
    }

    public boolean isCounted() {
        return counted;
    }

    public void setCounted(boolean counted) {
        this.counted = counted;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
