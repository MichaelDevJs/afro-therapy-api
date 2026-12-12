package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShareClickRepository extends JpaRepository<ShareClick, String> {
    List<ShareClick> findByCampaignId(String campaignId);
}
