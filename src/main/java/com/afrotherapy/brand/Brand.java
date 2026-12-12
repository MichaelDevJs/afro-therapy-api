package com.afrotherapy.brand;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "brands", indexes = {
        @Index(name = "idx_brand_status", columnList = "status"),
        @Index(name = "idx_brand_published", columnList = "published"),
        @Index(name = "idx_brand_category", columnList = "category"),
        @Index(name = "idx_brand_city", columnList = "city"),
        @Index(name = "idx_brand_country", columnList = "country"),
        @Index(name = "idx_brand_created", columnList = "created_at")
})
public class Brand {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 120)
    private String brandName;

    @Column(nullable = false, length = 120)
    private String founderName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 80)
    private String country;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(length = 300)
    private String websiteUrl;

    @Column(length = 300)
    private String instagramUrl;

    @Column(length = 300)
    private String tiktokUrl;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 40)
    private String participationType;

    @Column(nullable = false, length = 20)
    private String attendance;

    @Column(nullable = false)
    private boolean blackOwnedDeclared;

    @Column(nullable = false)
    private boolean displayPermission;

    @Column(nullable = false)
    private Instant privacyAcceptedAt;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(nullable = false)
    private boolean published;

    @Column(nullable = false, length = 20)
    private String source;

    @Column(length = 80)
    private String exhibitionSpot;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "brand_events", joinColumns = @JoinColumn(name = "brand_id"))
    @Column(name = "event_id", nullable = false, length = 80)
    private Set<String> eventIds = new LinkedHashSet<>();

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getFounderName() {
        return founderName;
    }

    public void setFounderName(String founderName) {
        this.founderName = founderName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public String getInstagramUrl() {
        return instagramUrl;
    }

    public void setInstagramUrl(String instagramUrl) {
        this.instagramUrl = instagramUrl;
    }

    public String getTiktokUrl() {
        return tiktokUrl;
    }

    public void setTiktokUrl(String tiktokUrl) {
        this.tiktokUrl = tiktokUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getParticipationType() {
        return participationType;
    }

    public void setParticipationType(String participationType) {
        this.participationType = participationType;
    }

    public String getAttendance() {
        return attendance;
    }

    public void setAttendance(String attendance) {
        this.attendance = attendance;
    }

    public boolean isBlackOwnedDeclared() {
        return blackOwnedDeclared;
    }

    public void setBlackOwnedDeclared(boolean blackOwnedDeclared) {
        this.blackOwnedDeclared = blackOwnedDeclared;
    }

    public boolean isDisplayPermission() {
        return displayPermission;
    }

    public void setDisplayPermission(boolean displayPermission) {
        this.displayPermission = displayPermission;
    }

    public Instant getPrivacyAcceptedAt() {
        return privacyAcceptedAt;
    }

    public void setPrivacyAcceptedAt(Instant privacyAcceptedAt) {
        this.privacyAcceptedAt = privacyAcceptedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getExhibitionSpot() {
        return exhibitionSpot;
    }

    public void setExhibitionSpot(String exhibitionSpot) {
        this.exhibitionSpot = exhibitionSpot;
    }

    public Set<String> getEventIds() {
        return eventIds;
    }

    public void replaceEventIds(Collection<String> ids) {
        eventIds.clear();
        if (ids != null) {
            eventIds.addAll(ids);
        }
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
}
