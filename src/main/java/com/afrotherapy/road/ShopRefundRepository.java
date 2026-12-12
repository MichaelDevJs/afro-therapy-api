package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShopRefundRepository extends JpaRepository<ShopRefund, String> {
    List<ShopRefund> findByOrderIdOrderByCreatedAtDesc(String orderId);
}
