package com.afrotherapy.contact;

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
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ContactService {

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);
    private static final Set<String> CATEGORIES = Set.of(
            "GENERAL",
            "ARTIST_BOOKINGS",
            "DJ_BOOKINGS",
            "TALENT",
            "CREATOR_PARTNERSHIPS",
            "SPONSORSHIPS",
            "PRODUCTION",
            "MEDIA"
    );

    private final ContactRepository contactRepository;
    private final MailGateway mailGateway;
    private final AfroTherapyProperties properties;

    public ContactService(ContactRepository contactRepository, MailGateway mailGateway, AfroTherapyProperties properties) {
        this.contactRepository = contactRepository;
        this.mailGateway = mailGateway;
        this.properties = properties;
    }

    @Transactional
    public ApiResponse<Void> submit(ContactRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(null, "Message received. We will reply by email.");
        }
        String category = request.category().trim().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(category)) {
            throw new ApiException(400, "Choose a valid enquiry category.");
        }

        Instant now = Instant.now();
        ContactMessage entry = new ContactMessage();
        entry.setId(UUID.randomUUID().toString());
        entry.setName(request.name().trim());
        entry.setEmail(request.email().trim());
        entry.setOrganisation(blankToNull(request.organisation()));
        entry.setCategory(category);
        entry.setSubject(request.subject().trim());
        entry.setMessage(request.message().trim());
        entry.setPrivacyAcceptedAt(now);
        entry.setCreatedAt(now);
        contactRepository.save(entry);
        log.info("Contact enquiry stored id={} category={}", entry.getId(), category);

        String inbox = inboxFor(category);
        if (!mailGateway.enabled()) {
            return ApiResponse.accepted(
                    "Your message is saved. Email delivery is not configured yet, so write to " + inbox + " if you need a reply soon."
            );
        }

        String text = """
                XFRORAVE enquiry
                Category: %s
                Name: %s
                Email: %s
                Organisation: %s

                %s
                """.formatted(
                category,
                entry.getName(),
                entry.getEmail(),
                entry.getOrganisation() == null ? "—" : entry.getOrganisation(),
                entry.getMessage()
        );
        mailGateway.send(inbox, "[XFRORAVE] " + entry.getSubject(), text);
        return ApiResponse.ok(null, "Message sent. We will reply by email.");
    }

    @Transactional(readOnly = true)
    public List<ContactMessage> listForAdmin() {
        return contactRepository.findAllByOrderByCreatedAtDesc();
    }

    private String inboxFor(String category) {
        AfroTherapyProperties.Emails emails = properties.emails();
        return switch (category) {
            case "ARTIST_BOOKINGS", "DJ_BOOKINGS" -> emails.booking();
            case "TALENT" -> emails.talent();
            case "CREATOR_PARTNERSHIPS" -> emails.creators();
            case "SPONSORSHIPS" -> emails.partnerships();
            case "MEDIA" -> emails.media();
            default -> emails.info();
        };
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
