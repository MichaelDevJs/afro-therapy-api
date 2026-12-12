package com.afrotherapy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "afrotherapy")
public record AfroTherapyProperties(
        String publicSiteUrl,
        Admin admin,
        Cors cors,
        RateLimit rateLimit,
        Storage storage,
        Mail mail,
        Emails emails,
        Brevo brevo,
        Stripe stripe,
        Spotify spotify
) {
    public AfroTherapyProperties {
        if (publicSiteUrl == null || publicSiteUrl.isBlank()) {
            publicSiteUrl = "http://localhost:3000";
        }
        if (admin == null || admin.password() == null) {
            admin = new Admin("");
        }
        if (cors == null || cors.allowedOrigins() == null || cors.allowedOrigins().isEmpty()) {
            cors = new Cors(List.of("http://localhost:3000"));
        }
        if (rateLimit == null || rateLimit.requests() <= 0 || rateLimit.windowSeconds() <= 0) {
            rateLimit = new RateLimit(8, 60);
        }
        if (storage == null || storage.dir() == null || storage.dir().isBlank()) {
            storage = new Storage("data/brands");
        }
        if (mail == null || mail.from() == null || mail.from().isBlank()) {
            mail = new Mail("XFRORAVE <info@afro-therapy.com>");
        }
        if (emails == null) {
            emails = new Emails(
                    "info@afro-therapy.com",
                    "booking@afro-therapy.com",
                    "partnerships@afro-therapy.com",
                    "talent@afro-therapy.com",
                    "creators@afro-therapy.com",
                    "media@afro-therapy.com"
            );
        }
        if (brevo == null) {
            brevo = new Brevo(false, "", null, null, "https://afro-therapy.com");
        }
        if (stripe == null) {
            stripe = new Stripe("", "");
        }
        if (spotify == null || spotify.clientId() == null || spotify.clientSecret() == null) {
            spotify = new Spotify("", "");
        }
    }

    public record Admin(String password) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(int requests, int windowSeconds) {
    }

    public record Storage(String dir) {
    }

    public record Mail(String from) {
    }

    public record Emails(
            String info,
            String booking,
            String partnerships,
            String talent,
            String creators,
            String media
    ) {
    }

    public record Brevo(
            boolean enabled,
            String apiKey,
            Long listId,
            Long templateId,
            String redirectionUrl
    ) {
    }

    public record Stripe(String secretKey, String webhookSecret) {
    }

    public record Spotify(String clientId, String clientSecret) {
    }
}
