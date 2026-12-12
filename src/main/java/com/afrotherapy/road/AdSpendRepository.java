package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdSpendRepository extends JpaRepository<AdSpend, String> {
    List<AdSpend> findByCampaignIdOrderByRecordedAtDesc(String campaignId);
}
