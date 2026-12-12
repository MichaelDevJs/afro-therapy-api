package com.afrotherapy.music;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dj_sessions", indexes = {
        @Index(name = "idx_session_status", columnList = "status")
})
public class DjSession {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true)
    private int sessionNumber;

    @Column(nullable = false, length = 160)
    private String title;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "dj_profile_id", nullable = false)
    private TalentProfile dj;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "session_communities", joinColumns = @JoinColumn(name = "session_id"))
    @Column(name = "community_id", length = 64)
    private List<String> communityIds = new ArrayList<>();

    @Column(length = 2)
    private String countryCode;

    @Column(length = 48)
    private String thumbnailStorageName;

    @Column(length = 500)
    private String youtubeUrl;

    @Column(length = 16)
    private String duration;

    @Column(columnDefinition = "text")
    private String tracklist;

    private LocalDate recordedOn;

    private LocalDate publicationDate;

    @Column(nullable = false, length = 16)
    private String djPermission;

    @Column(nullable = false, length = 16)
    private String rightsStatus;

    @Column(nullable = false)
    private boolean featured;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private Instant publishedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getSessionNumber() {
        return sessionNumber;
    }

    public void setSessionNumber(int sessionNumber) {
        this.sessionNumber = sessionNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public TalentProfile getDj() {
        return dj;
    }

    public void setDj(TalentProfile dj) {
        this.dj = dj;
    }

    public List<String> getCommunityIds() {
        return communityIds;
    }

    public void setCommunityIds(List<String> communityIds) {
        this.communityIds = communityIds;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getThumbnailStorageName() {
        return thumbnailStorageName;
    }

    public void setThumbnailStorageName(String thumbnailStorageName) {
        this.thumbnailStorageName = thumbnailStorageName;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public void setYoutubeUrl(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getTracklist() {
        return tracklist;
    }

    public void setTracklist(String tracklist) {
        this.tracklist = tracklist;
    }

    public LocalDate getRecordedOn() {
        return recordedOn;
    }

    public void setRecordedOn(LocalDate recordedOn) {
        this.recordedOn = recordedOn;
    }

    public LocalDate getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(LocalDate publicationDate) {
        this.publicationDate = publicationDate;
    }

    public String getDjPermission() {
        return djPermission;
    }

    public void setDjPermission(String djPermission) {
        this.djPermission = djPermission;
    }

    public String getRightsStatus() {
        return rightsStatus;
    }

    public void setRightsStatus(String rightsStatus) {
        this.rightsStatus = rightsStatus;
    }

    public boolean isFeatured() {
        return featured;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
