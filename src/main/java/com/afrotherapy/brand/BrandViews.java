package com.afrotherapy.brand;

import java.time.Instant;
import java.util.List;

public final class BrandViews {

    private BrandViews() {
    }

    public record AssetView(
            String id,
            String kind,
            String originalFilename,
            String contentType,
            long byteSize,
            String path
    ) {
        static AssetView from(BrandAsset asset, String path) {
            return new AssetView(
                    asset.getId(),
                    asset.getKind(),
                    asset.getOriginalFilename(),
                    asset.getContentType(),
                    asset.getByteSize(),
                    path
            );
        }
    }

    public record PublicBrand(
            String id,
            String brandName,
            String founderName,
            String city,
            String country,
            String category,
            String websiteUrl,
            String instagramUrl,
            String tiktokUrl,
            String description,
            String participationType,
            String status,
            boolean paidSponsor,
            List<String> eventIds,
            List<AssetView> assets
    ) {
        static PublicBrand from(Brand brand, List<BrandAsset> assets) {
            return new PublicBrand(
                    brand.getId(),
                    brand.getBrandName(),
                    brand.getFounderName(),
                    brand.getCity(),
                    brand.getCountry(),
                    brand.getCategory(),
                    brand.getWebsiteUrl(),
                    brand.getInstagramUrl(),
                    brand.getTiktokUrl(),
                    brand.getDescription(),
                    brand.getParticipationType(),
                    brand.getStatus(),
                    false,
                    List.copyOf(brand.getEventIds()),
                    assets.stream()
                            .map(asset -> AssetView.from(asset, "/api/v1/brands/" + brand.getId() + "/assets/" + asset.getId()))
                            .toList()
            );
        }
    }

    public record AdminBrand(
            String id,
            String brandName,
            String founderName,
            String email,
            String city,
            String country,
            String category,
            String websiteUrl,
            String instagramUrl,
            String tiktokUrl,
            String description,
            String participationType,
            String attendance,
            boolean blackOwnedDeclared,
            boolean displayPermission,
            String status,
            boolean published,
            boolean paidSponsor,
            String source,
            String exhibitionSpot,
            List<String> eventIds,
            List<AssetView> assets,
            Instant privacyAcceptedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        static AdminBrand from(Brand brand, List<BrandAsset> assets) {
            return new AdminBrand(
                    brand.getId(),
                    brand.getBrandName(),
                    brand.getFounderName(),
                    brand.getEmail(),
                    brand.getCity(),
                    brand.getCountry(),
                    brand.getCategory(),
                    brand.getWebsiteUrl(),
                    brand.getInstagramUrl(),
                    brand.getTiktokUrl(),
                    brand.getDescription(),
                    brand.getParticipationType(),
                    brand.getAttendance(),
                    brand.isBlackOwnedDeclared(),
                    brand.isDisplayPermission(),
                    brand.getStatus(),
                    brand.isPublished(),
                    false,
                    brand.getSource(),
                    brand.getExhibitionSpot(),
                    List.copyOf(brand.getEventIds()),
                    assets.stream()
                            .map(asset -> AssetView.from(asset, "/api/v1/admin/brands/" + brand.getId() + "/assets/" + asset.getId()))
                            .toList(),
                    brand.getPrivacyAcceptedAt(),
                    brand.getCreatedAt(),
                    brand.getUpdatedAt()
            );
        }
    }
}
