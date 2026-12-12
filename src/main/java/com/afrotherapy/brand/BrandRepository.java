package com.afrotherapy.brand;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BrandRepository extends JpaRepository<Brand, String> {

    List<Brand> findAllByOrderByCreatedAtDesc();

    List<Brand> findByPublishedTrueOrderByBrandNameAsc();
}
