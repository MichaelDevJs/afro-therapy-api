package com.afrotherapy.waitlist;

import com.afrotherapy.common.ApiException;
import com.afrotherapy.common.ApiResponse;
import com.afrotherapy.config.AfroTherapyProperties;
import com.afrotherapy.notification.BrevoClient;
import com.afrotherapy.notification.MailGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class WaitlistService {

    static final String PENDING = "PENDING";
    static final String PENDING_PROVIDER = "PENDING_PROVIDER";
    static final String CONFIRMED = "CONFIRMED";
    static final String UNSUBSCRIBED = "UNSUBSCRIBED";

    private static final Logger log = LoggerFactory.getLogger(WaitlistService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final WaitlistRepository waitlistRepository;
    private final MailGateway mailGateway;
    private final BrevoClient brevoClient;
    private final AfroTherapyProperties properties;

    public WaitlistService(
            WaitlistRepository waitlistRepository,
            MailGateway mailGateway,
            BrevoClient brevoClient,
            AfroTherapyProperties properties
    ) {
        this.waitlistRepository = waitlistRepository;
        this.mailGateway = mailGateway;
        this.brevoClient = brevoClient;
        this.properties = properties;
    }

    @Transactional
    public ApiResponse<Void> join(WaitlistRequest request) {
        if (StringUtils.hasText(request.website())) {
            return ApiResponse.ok(null, "Check your inbox to confirm your place on the waitlist.");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        WaitlistSignup active = waitlistRepository
                .findFirstByEmailAndStatusNotOrderByCreatedAtDesc(email, UNSUBSCRIBED)
                .orElse(null);

        if (active != null && (CONFIRMED.equals(active.getStatus()) || PENDING_PROVIDER.equals(active.getStatus()))) {
            return ApiResponse.ok(null, "You are already on the waitlist.");
        }

        if (active != null && PENDING.equals(active.getStatus())) {
            deliverConfirmation(active);
            log.info("Waitlist confirmation resent id={}", active.getId());
            return confirmationResponse();
        }

        Instant now = Instant.now();
        WaitlistSignup created = new WaitlistSignup();
        created.setId(UUID.randomUUID().toString());
        created.setEmail(email);
        created.setFirstName(blankToNull(request.firstName()));
        created.setCity(request.city().trim());
        created.setCountry(request.country().trim());
        created.setInterests(cleanInterests(request.interests()));
        created.setConsentAt(now);
        created.setStatus(PENDING);
        created.setConfirmToken(token());
        created.setUnsubscribeToken(token());
        created.setCreatedAt(now);

        if (brevoClient.enabled() && !mailGateway.enabled()) {
            brevoClient.requestDoubleOptIn(email, created.getFirstName(), created.getCity(), created.getCountry());
            created.setStatus(PENDING_PROVIDER);
            created.setProvider("BREVO");
        }

        waitlistRepository.save(created);
        log.info("Waitlist submission stored id={} status={}", created.getId(), created.getStatus());

        if (PENDING.equals(created.getStatus())) {
            deliverConfirmation(created);
        }
        return confirmationResponse();
    }

    @Transactional
    public ApiResponse<Void> confirm(String token) {
        return updateByToken(token, true);
    }

    @Transactional
    public ApiResponse<Void> unsubscribe(String token) {
        return updateByToken(token, false);
    }

    @Transactional(readOnly = true)
    public List<WaitlistSignup> listForAdmin() {
        return waitlistRepository.findAllByOrderByCreatedAtDesc();
    }

    private ApiResponse<Void> updateByToken(String token, boolean confirm) {
        if (!StringUtils.hasText(token) || token.length() > 128) {
            throw new ApiException(400, "This link is not valid.");
        }
        WaitlistSignup entry = (confirm
                ? waitlistRepository.findByConfirmToken(token)
                : waitlistRepository.findByUnsubscribeToken(token))
                .orElseThrow(() -> new ApiException(404, "This link is not valid."));

        if (confirm) {
            if (UNSUBSCRIBED.equals(entry.getStatus())) {
                throw new ApiException(409, "This subscription was cancelled. Join the waitlist again from the website.");
            }
            if (CONFIRMED.equals(entry.getStatus())) {
                return ApiResponse.ok(null, "Your place on the waitlist is already confirmed.");
            }
            entry.setStatus(CONFIRMED);
            entry.setConfirmedAt(Instant.now());
            waitlistRepository.save(entry);
            if (brevoClient.enabled()) {
                try {
                    brevoClient.addConfirmedContact(entry.getEmail(), entry.getFirstName(), entry.getCity(), entry.getCountry());
                } catch (RuntimeException ex) {
                    log.warn("Waitlist confirmed locally but the email provider sync failed id={}", entry.getId());
                }
            }
            log.info("Waitlist confirmed id={}", entry.getId());
            return ApiResponse.ok(null, "You are confirmed. We will write when tickets open.");
        }

        if (UNSUBSCRIBED.equals(entry.getStatus())) {
            return ApiResponse.ok(null, "You are already unsubscribed.");
        }
        String provider = entry.getProvider();
        entry.setStatus(UNSUBSCRIBED);
        entry.setUnsubscribedAt(Instant.now());
        waitlistRepository.save(entry);
        if (brevoClient.enabled() && "BREVO".equals(provider)) {
            brevoClient.removeFromList(entry.getEmail());
        }
        log.info("Waitlist unsubscribed id={}", entry.getId());
        return ApiResponse.ok(null, "You have been unsubscribed.");
    }

    private void deliverConfirmation(WaitlistSignup entry) {
        if (!mailGateway.enabled()) {
            return;
        }
        String site = properties.publicSiteUrl().replaceAll("/$", "");
        String text = """
                XFRORAVE

                Confirm your place on the waitlist:
                %s/waitlist/confirm?token=%s

                If you did not ask for this, you can ignore this email.

                Unsubscribe:
                %s/waitlist/unsubscribe?token=%s
                """.formatted(site, entry.getConfirmToken(), site, entry.getUnsubscribeToken());
        mailGateway.send(entry.getEmail(), "Confirm your XFRORAVE waitlist", text);
    }

    private ApiResponse<Void> confirmationResponse() {
        if (mailGateway.enabled() || brevoClient.enabled()) {
            return ApiResponse.ok(null, "Check your inbox to confirm your place on the waitlist.");
        }
        return ApiResponse.accepted(
                "Your details are saved. Confirmation email is not configured in this environment yet."
        );
    }

    private List<String> cleanInterests(List<String> interests) {
        if (interests == null || interests.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> cleaned = new ArrayList<>();
        for (String interest : interests) {
            if (!StringUtils.hasText(interest)) {
                continue;
            }
            String value = interest.trim();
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

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String token() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
