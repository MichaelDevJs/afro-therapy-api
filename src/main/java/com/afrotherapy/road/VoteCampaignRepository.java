package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoteCampaignRepository extends JpaRepository<VoteCampaign, String> {
    Optional<VoteCampaign> findBySlug(String slug);
}
