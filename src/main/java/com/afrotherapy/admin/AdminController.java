package com.afrotherapy.admin;

import com.afrotherapy.application.ApplicationService;
import com.afrotherapy.application.ProgrammeApplication;
import com.afrotherapy.brand.BrandService;
import com.afrotherapy.common.ApiResponse;
import com.afrotherapy.music.MusicService;
import com.afrotherapy.contact.ContactMessage;
import com.afrotherapy.contact.ContactService;
import com.afrotherapy.waitlist.WaitlistService;
import com.afrotherapy.waitlist.WaitlistSignup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminSessionService sessions;
    private final WaitlistService waitlistService;
    private final ContactService contactService;
    private final ApplicationService applicationService;
    private final BrandService brandService;
    private final MusicService musicService;

    public AdminController(
            AdminSessionService sessions,
            WaitlistService waitlistService,
            ContactService contactService,
            ApplicationService applicationService,
            BrandService brandService,
            MusicService musicService
    ) {
        this.sessions = sessions;
        this.waitlistService = waitlistService;
        this.contactService = contactService;
        this.applicationService = applicationService;
        this.brandService = brandService;
        this.musicService = musicService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, String>> login(@Valid @RequestBody LoginRequest request) {
        String token = sessions.login(request.password());
        return ApiResponse.ok(Map.of("token", token), "Desk open.");
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Integer>> overview() {
        return ApiResponse.ok(Map.of(
                "waitlist", waitlistService.listForAdmin().size(),
                "contacts", contactService.listForAdmin().size(),
                "applications", applicationService.listForAdmin().size(),
                "brands", brandService.count(),
                "playlists", musicService.playlistCount(),
                "sessions", musicService.sessionCount()
        ), "OK");
    }

    @GetMapping("/waitlist")
    public ApiResponse<List<WaitlistView>> waitlist() {
        List<WaitlistView> rows = waitlistService.listForAdmin().stream().map(WaitlistView::from).toList();
        return ApiResponse.ok(rows, "OK");
    }

    @GetMapping("/contacts")
    public ApiResponse<List<ContactView>> contacts() {
        List<ContactView> rows = contactService.listForAdmin().stream().map(ContactView::from).toList();
        return ApiResponse.ok(rows, "OK");
    }

    @GetMapping("/applications")
    public ApiResponse<List<ApplicationView>> applications() {
        List<ApplicationView> rows = applicationService.listForAdmin().stream().map(ApplicationView::from).toList();
        return ApiResponse.ok(rows, "OK");
    }

    public record LoginRequest(@NotBlank(message = "Password is required") String password) {
    }

    public record WaitlistView(
            String id,
            String email,
            String firstName,
            String city,
            String country,
            List<String> interests,
            String status,
            Instant consentAt,
            Instant createdAt,
            Instant confirmedAt,
            Instant unsubscribedAt
    ) {
        static WaitlistView from(WaitlistSignup row) {
            return new WaitlistView(
                    row.getId(),
                    row.getEmail(),
                    row.getFirstName(),
                    row.getCity(),
                    row.getCountry(),
                    row.getInterests(),
                    row.getStatus(),
                    row.getConsentAt(),
                    row.getCreatedAt(),
                    row.getConfirmedAt(),
                    row.getUnsubscribedAt()
            );
        }
    }

    public record ContactView(
            String id,
            String name,
            String email,
            String organisation,
            String category,
            String subject,
            String message,
            Instant privacyAcceptedAt,
            Instant createdAt
    ) {
        static ContactView from(ContactMessage row) {
            return new ContactView(
                    row.getId(),
                    row.getName(),
                    row.getEmail(),
                    row.getOrganisation(),
                    row.getCategory(),
                    row.getSubject(),
                    row.getMessage(),
                    row.getPrivacyAcceptedAt(),
                    row.getCreatedAt()
            );
        }
    }

    public record ApplicationView(
            String id,
            String name,
            String email,
            String applicationType,
            String organisation,
            String city,
            String country,
            String link,
            List<String> communities,
            String message,
            Instant privacyAcceptedAt,
            Instant createdAt
    ) {
        static ApplicationView from(ProgrammeApplication row) {
            return new ApplicationView(
                    row.getId(),
                    row.getName(),
                    row.getEmail(),
                    row.getApplicationType(),
                    row.getOrganisation(),
                    row.getCity(),
                    row.getCountry(),
                    row.getLink(),
                    row.getCommunities(),
                    row.getMessage(),
                    row.getPrivacyAcceptedAt(),
                    row.getCreatedAt()
            );
        }
    }
}
