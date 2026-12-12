package com.afrotherapy.road;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "share_clicks", indexes = {
        @Index(name = "idx_share_artist", columnList = "artist_slug")
})
public class ShareClick {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String campaignId;

    @Column(nullable = false, length = 80)
    private String artistSlug;

    @Column(length = 16)
    private String referralCode;

    @Column(nullable = false)
    private Instant createdAt;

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

    public String getArtistSlug() {
        return artistSlug;
    }

    public void setArtistSlug(String artistSlug) {
        this.artistSlug = artistSlug;
    }

    public String getReferralCode() {
        return referralCode;
    }

    public void setReferralCode(String referralCode) {
        this.referralCode = referralCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
