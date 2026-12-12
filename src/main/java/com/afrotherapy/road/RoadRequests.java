package com.afrotherapy.road;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class RoadRequests {

    private RoadRequests() {
    }

    public record VoteRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 80) String artistSlug,
            @NotBlank @Size(max = 48) String communityId,
            @Size(max = 80) String city,
            @Size(max = 80) String country,
            boolean marketingConsent,
            @Size(max = 16) String referralCode,
            @Size(max = 200) String website
    ) {
    }

    public record ConfirmRequest(@NotBlank @Size(max = 128) String token) {
    }

    public record NominationRequest(
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 48) String communityId,
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 1000) String note,
            @Size(max = 200) String website
    ) {
    }

    public record ShareRequest(
            @NotBlank @Size(max = 80) String artistSlug,
            @Size(max = 16) String referralCode,
            @Size(max = 200) String website
    ) {
    }

    public record CheckoutLine(@NotBlank @Size(max = 80) String slug, @Min(1) @Max(4) int quantity) {
    }

    public record CheckoutRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 120) String shipName,
            @NotBlank @Size(max = 160) String line1,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 20) String postalCode,
            @NotBlank @Size(max = 80) String country,
            @NotEmpty @Size(max = 8) List<CheckoutLine> lines,
            @Size(max = 200) String website
    ) {
    }

    public record CampaignWrite(@NotBlank @Size(max = 160) String name, @Size(max = 80) String slug) {
    }

    public record StatusWrite(@NotBlank @Size(max = 16) String status) {
    }

    public record ArtistWrite(
            @NotBlank @Size(max = 36) String campaignId,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 48) String communityId,
            @Min(1) @Max(10_000_000) Integer voteGoal,
            @Size(max = 2) String countryCode,
            @Size(max = 80) String city,
            Boolean featured,
            @Size(max = 300) String imageUrl,
            @Min(0) @Max(10_000_000) Integer shownVotes,
            @Size(max = 300) String instagramUrl,
            @Size(max = 300) String spotifyUrl,
            @Size(max = 300) String youtubeUrl,
            @Size(max = 300) String tiktokUrl,
            @Size(max = 300) String xUrl
    ) {
    }

    public record ArtistPresentation(
            @Min(1) @Max(10_000_000) Integer voteGoal,
            @Size(max = 2) String countryCode,
            @Size(max = 80) String city,
            Boolean featured,
            @Size(max = 300) String imageUrl,
            @Min(0) @Max(10_000_000) Integer shownVotes,
            @Size(max = 300) String instagramUrl,
            @Size(max = 300) String spotifyUrl,
            @Size(max = 300) String youtubeUrl,
            @Size(max = 300) String tiktokUrl,
            @Size(max = 300) String xUrl
    ) {
    }

    public record BotWrite(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 300) String imageUrl,
            Boolean active,
            @Min(0) @Max(10_000) Integer sortOrder,
            @Size(max = 30) List<@Size(max = 36) String> artistIds
    ) {
    }

    public record ProductWrite(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 48) String communityId,
            @Size(max = 1000) String description,
            @Size(max = 300) String photoUrl,
            @Min(0) int priceCents,
            @Size(max = 3) String currency,
            @Min(0) int stock,
            boolean preorderEnabled,
            boolean active,
            boolean identifierRequired,
            @Size(max = 40) String collection,
            @Size(max = 2) String countryCode,
            @Size(max = 200) String colours,
            @Size(max = 120) String sizes,
            @Min(0) Integer compareAtCents,
            @Min(0) Integer manufacturingCostCents,
            @Min(0) Integer landedCostCents,
            @Size(max = 64) String sku,
            @Min(0) Integer reservedQuantity,
            @Min(0) Integer soldQuantity,
            @Size(max = 120) String supplier,
            @Size(max = 80) String supplierSku,
            @Size(max = 80) String nfcChipType,
            Boolean featured,
            Boolean limitedEdition,
            @Size(max = 16) String publication,
            @Min(0) Integer displayOrder,
            @Size(max = 24) String availability,
            @Size(max = 300) String frontImageUrl,
            @Size(max = 300) String backImageUrl,
            @Size(max = 32) String fulfilmentMethod
    ) {
    }

    public record StockWrite(@Min(0) int stock) {
    }

    public record SpendWrite(@Min(1) int amountCents, @NotBlank @Size(max = 200) String note) {
    }

    public record RefundWrite(@Min(1) int amountCents, @NotBlank @Size(max = 300) String reason) {
    }
}
