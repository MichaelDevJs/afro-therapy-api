package com.afrotherapy.screen;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "screen_slides", indexes = {
        @Index(name = "idx_screen_slide_playlist", columnList = "playlist_id, sort_order")
})
public class ScreenSlide {

    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 36)
    private String playlistId;

    @Column(nullable = false)
    private int sortOrder;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(nullable = false, length = 24)
    private String kind;

    @Column(length = 160)
    private String headline;

    @Column(length = 600)
    private String description;

    @Column(length = 200)
    private String overlay;

    @Column(length = 40)
    private String ctaLabel;

    @Column(length = 300)
    private String ctaHref;

    @Column(nullable = false, length = 7)
    private String background;

    @Column(nullable = false, length = 16)
    private String mediaPosition;

    @Column(nullable = false)
    private int durationMs;

    @Column(nullable = false, length = 16)
    private String transition;

    private Instant publishAt;

    private Instant unpublishAt;

    private Instant countdownAt;

    @Column(length = 36)
    private String desktopAssetId;

    @Column(length = 36)
    private String mobileAssetId;

    @Column(length = 36)
    private String stillAssetId;

    @Column(nullable = false)
    private boolean showWordmark;

    @Column(nullable = false)
    private boolean showSymbol;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPlaylistId() {
        return playlistId;
    }

    public void setPlaylistId(String playlistId) {
        this.playlistId = playlistId;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOverlay() {
        return overlay;
    }

    public void setOverlay(String overlay) {
        this.overlay = overlay;
    }

    public String getCtaLabel() {
        return ctaLabel;
    }

    public void setCtaLabel(String ctaLabel) {
        this.ctaLabel = ctaLabel;
    }

    public String getCtaHref() {
        return ctaHref;
    }

    public void setCtaHref(String ctaHref) {
        this.ctaHref = ctaHref;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public String getMediaPosition() {
        return mediaPosition;
    }

    public void setMediaPosition(String mediaPosition) {
        this.mediaPosition = mediaPosition;
    }

    public int getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(int durationMs) {
        this.durationMs = durationMs;
    }

    public String getTransition() {
        return transition;
    }

    public void setTransition(String transition) {
        this.transition = transition;
    }

    public Instant getPublishAt() {
        return publishAt;
    }

    public void setPublishAt(Instant publishAt) {
        this.publishAt = publishAt;
    }

    public Instant getUnpublishAt() {
        return unpublishAt;
    }

    public void setUnpublishAt(Instant unpublishAt) {
        this.unpublishAt = unpublishAt;
    }

    public Instant getCountdownAt() {
        return countdownAt;
    }

    public void setCountdownAt(Instant countdownAt) {
        this.countdownAt = countdownAt;
    }

    public String getDesktopAssetId() {
        return desktopAssetId;
    }

    public void setDesktopAssetId(String desktopAssetId) {
        this.desktopAssetId = desktopAssetId;
    }

    public String getMobileAssetId() {
        return mobileAssetId;
    }

    public void setMobileAssetId(String mobileAssetId) {
        this.mobileAssetId = mobileAssetId;
    }

    public String getStillAssetId() {
        return stillAssetId;
    }

    public void setStillAssetId(String stillAssetId) {
        this.stillAssetId = stillAssetId;
    }

    public boolean isShowWordmark() {
        return showWordmark;
    }

    public void setShowWordmark(boolean showWordmark) {
        this.showWordmark = showWordmark;
    }

    public boolean isShowSymbol() {
        return showSymbol;
    }

    public void setShowSymbol(boolean showSymbol) {
        this.showSymbol = showSymbol;
    }
}
