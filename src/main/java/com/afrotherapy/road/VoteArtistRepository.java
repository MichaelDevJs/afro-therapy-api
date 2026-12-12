package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoteArtistRepository extends JpaRepository<VoteArtist, String> {
    Optional<VoteArtist> findByCampaignIdAndSlug(String campaignId, String slug);

    List<VoteArtist> findByCampaignIdAndStatusOrderByNameAsc(String campaignId, String status);

    List<VoteArtist> findByCampaignIdOrderByCreatedAtDesc(String campaignId);

    boolean existsByCampaignIdAndSlug(String campaignId, String slug);
}
