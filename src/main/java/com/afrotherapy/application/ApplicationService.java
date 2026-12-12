package com.afrotherapy.application;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import com.afrotherapy.config.AfroTherapyProperties;
import com.afrotherapy.notification.MailGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);
    private static final Set<String> TYPES = Set.of(
            "ARTIST",
            "DJ",
            "DANCER",
            "INFLUENCER",
            "CREATOR",
            "PROMOTER",
            "SPONSOR",
            "PHOTOGRAPHER",
            "VIDEOGRAPHER"
    );

    private final ApplicationRepository applicationRepository;
    private final MailGateway mailGateway;
    private final AfroTherapyProperties properties;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            MailGateway mailGateway,
            AfroTherapyProperties properties
    ) {
        this.applicationRepository = applicationRepository;
        this.mailGateway = mailGateway;
        this.properties = properties;
    }

    @Transactional
    public ApiResponse<Void> submit(ApplicationRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(null, "Application received. We will reply by email.");
        }
        String type = request.applicationType().trim().toUpperCase(Locale.ROOT);
        if (!TYPES.contains(type)) {
            throw new ApiException(400, "Choose a valid application type.");
        }

        Instant now = Instant.now();
        ProgrammeApplication entry = new ProgrammeApplication();
        entry.setId(UUID.randomUUID().toString());
        entry.setName(request.name().trim());
        entry.setEmail(request.email().trim());
        entry.setApplicationType(type);
        entry.setOrganisation(blankToNull(request.organisation()));
        entry.setCity(blankToNull(request.city()));
        entry.setCountry(blankToNull(request.country()));
        entry.setLink(blankToNull(request.link()));
        entry.setCommunities(cleanCommunities(request.communities()));
        entry.setMessage(request.message().trim());
        entry.setPrivacyAcceptedAt(now);
        entry.setCreatedAt(now);
        applicationRepository.save(entry);
        log.info("Application stored id={} type={}", entry.getId(), type);

        String inbox = inboxFor(type);
        if (!mailGateway.enabled()) {
            return ApiResponse.accepted(
                    "Your application is saved. Email delivery is not configured yet, so write to " + inbox + " if you need a reply soon."
            );
        }

        String text = """
                XFRORAVE application
                Type: %s
                Name: %s
                Email: %s
                Organisation: %s
                City: %s
                Country: %s
                Link: %s
                Communities: %s

                %s
                """.formatted(
                type,
                entry.getName(),
                entry.getEmail(),
                display(entry.getOrganisation()),
                display(entry.getCity()),
                display(entry.getCountry()),
                display(entry.getLink()),
                entry.getCommunities().isEmpty() ? "—" : String.join(", ", entry.getCommunities()),
                entry.getMessage()
        );
        mailGateway.send(inbox, "[XFRORAVE] " + type + " application", text);
        return ApiResponse.ok(null, "Application sent. We will reply by email.");
    }

    @Transactional(readOnly = true)
    public List<ProgrammeApplication> listForAdmin() {
        return applicationRepository.findAllByOrderByCreatedAtDesc();
    }

    private String inboxFor(String type) {
        AfroTherapyProperties.Emails emails = properties.emails();
        return switch (type) {
            case "ARTIST", "DJ" -> emails.booking();
            case "DANCER", "INFLUENCER", "CREATOR" -> emails.creators();
            case "PROMOTER", "SPONSOR" -> emails.partnerships();
            case "PHOTOGRAPHER", "VIDEOGRAPHER" -> emails.media();
            default -> emails.talent();
        };
    }

    private String display(String value) {
        return value == null ? "—" : value;
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private List<String> cleanCommunities(List<String> communities) {
        if (communities == null || communities.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> cleaned = new ArrayList<>();
        for (String community : communities) {
            if (!StringUtils.hasText(community)) {
                continue;
            }
            String value = community.trim();
            if (value.length() > 48 || cleaned.contains(value)) {
                continue;
            }
            cleaned.add(value);
            if (cleaned.size() == 12) {
                break;
            }
        }
        return cleaned;
    }
}
