package com.afrotherapy.brand;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BrandAssetRepository extends JpaRepository<BrandAsset, String> {

    List<BrandAsset> findByBrand_IdIn(Collection<String> brandIds);

    List<BrandAsset> findByBrand_IdOrderByCreatedAtAsc(String brandId);

    Optional<BrandAsset> findByIdAndBrand_Id(String id, String brandId);

    long countByBrand_IdAndKind(String brandId, String kind);
}
