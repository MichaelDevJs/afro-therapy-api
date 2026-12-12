package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CityAskNameRepository extends JpaRepository<CityAskName, String> {
    List<CityAskName> findByAskIdOrderByCreatedAtAsc(String askId);
}
