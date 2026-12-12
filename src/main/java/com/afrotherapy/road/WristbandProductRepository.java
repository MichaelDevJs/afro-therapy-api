package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WristbandProductRepository extends JpaRepository<WristbandProduct, String> {
    Optional<WristbandProduct> findBySlug(String slug);

    List<WristbandProduct> findByActiveTrueOrderByNameAsc();
}
