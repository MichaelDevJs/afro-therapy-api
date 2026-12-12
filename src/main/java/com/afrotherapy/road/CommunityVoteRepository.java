package com.afrotherapy.road;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommunityVoteRepository extends JpaRepository<CommunityVote, String> {
    Optional<CommunityVote> findByCampaignIdAndVoterIdAndCommunityId(String campaignId, String voterId, String communityId);

    List<CommunityVote> findByVoterId(String voterId);

    List<CommunityVote> findByCampaignIdAndCountedTrue(String campaignId);

    void deleteByArtistId(String artistId);
}
