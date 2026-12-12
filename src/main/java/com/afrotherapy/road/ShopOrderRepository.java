package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, String> {
    Optional<ShopOrder> findByPublicToken(String publicToken);

    List<ShopOrder> findAllByOrderByCreatedAtDesc();

    List<ShopOrder> findByStatus(String status);
}
