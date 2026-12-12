package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface XrBotRepository extends JpaRepository<XrBot, String> {
    List<XrBot> findAllByOrderBySortOrderAscNameAsc();

    List<XrBot> findByActiveTrueOrderBySortOrderAscNameAsc();
}
