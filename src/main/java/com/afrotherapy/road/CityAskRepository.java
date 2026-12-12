package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CityAskRepository extends JpaRepository<CityAsk, String> {
    List<CityAsk> findAllByOrderByCreatedAtDesc();
}
