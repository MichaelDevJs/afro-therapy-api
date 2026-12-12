package com.afrotherapy.road;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RoadSeed implements ApplicationRunner {

    private final VoteCampaignRepository campaigns;

    public RoadSeed(VoteCampaignRepository campaigns) {
        this.campaigns = campaigns;
    }

    @Override
    public void run(ApplicationArguments args) {
        var existing = campaigns.findBySlug("road-to-2027");
        if (existing.isPresent()) {
            VoteCampaign campaign = existing.get();
            if ("Road to Afro Therapy 2027".equals(campaign.getName())) {
                campaign.setName("Road to XFRORAVE +");
                campaign.setUpdatedAt(Instant.now());
                campaigns.save(campaign);
            }
            return;
        }
        VoteCampaign campaign = new VoteCampaign();
        campaign.setId("road-to-2027");
        campaign.setSlug("road-to-2027");
        campaign.setName("Road to XFRORAVE +");
        campaign.setStatus(VoteCampaign.DRAFT);
        campaign.setCreatedAt(Instant.now());
        campaign.setUpdatedAt(campaign.getCreatedAt());
        campaigns.save(campaign);
    }
}
