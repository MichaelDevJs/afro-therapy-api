package com.afrotherapy.road;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "vote_artists", uniqueConstraints = {
        @UniqueConstraint(name = "uk_vote_artist_slug", columnNames = {"campaign_id", "slug"})
}, indexes = {
        @Index(name = "idx_vote_artist_campaign", columnList = "campaign_id")
})
public class VoteArtist {

    public static final String PUBLISHED = "PUBLISHED";
    public static final String NOMINATED = "NOMINATED";
    public static final String REJECTED = "REJECTED";

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String campaignId;

    @Column(nullable = false, length = 80)
    private String slug;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 48)
    private String communityId;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(length = 254)
    private String nomineeEmail;

    @Column(length = 1000)
    private String note;

    private Integer voteGoal;

    @Column(length = 2)
    private String countryCode;

    @Column(length = 80)
    private String city;

    @Column(length = 300)
    private String imageUrl;

    private Boolean featured;

    private Integer shownVotes;

    @Column(length = 300)
    private String instagramUrl;

    @Column(length = 300)
    private String spotifyUrl;

    @Column(length = 300)
    private String youtubeUrl;

    @Column(length = 300)
    private String tiktokUrl;

    @Column(length = 300)
    private String xUrl;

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

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCommunityId() {
        return communityId;
    }

    public void setCommunityId(String communityId) {
        this.communityId = communityId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNomineeEmail() {
        return nomineeEmail;
    }

    public void setNomineeEmail(String nomineeEmail) {
        this.nomineeEmail = nomineeEmail;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Integer getVoteGoal() {
        return voteGoal;
    }

    public void setVoteGoal(Integer voteGoal) {
        this.voteGoal = voteGoal;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Boolean getFeatured() {
        return featured;
    }

    public void setFeatured(Boolean featured) {
        this.featured = featured;
    }

    public Integer getShownVotes() {
        return shownVotes;
    }

    public void setShownVotes(Integer shownVotes) {
        this.shownVotes = shownVotes;
    }

    public String getInstagramUrl() {
        return instagramUrl;
    }

    public void setInstagramUrl(String instagramUrl) {
        this.instagramUrl = instagramUrl;
    }

    public String getSpotifyUrl() {
        return spotifyUrl;
    }

    public void setSpotifyUrl(String spotifyUrl) {
        this.spotifyUrl = spotifyUrl;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public void setYoutubeUrl(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
    }

    public String getTiktokUrl() {
        return tiktokUrl;
    }

    public void setTiktokUrl(String tiktokUrl) {
        this.tiktokUrl = tiktokUrl;
    }

    public String getXUrl() {
        return xUrl;
    }

    public void setXUrl(String xUrl) {
        this.xUrl = xUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
