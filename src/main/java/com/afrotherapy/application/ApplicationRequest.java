package com.afrotherapy.application;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ApplicationRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name is too long")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Application type is required")
        @Size(max = 40)
        String applicationType,

        @Size(max = 160, message = "Organisation is too long")
        String organisation,

        @Size(max = 80, message = "City is too long")
        String city,

        @Size(max = 80, message = "Country is too long")
        String country,

        @Size(max = 300, message = "Link is too long")
        String link,

        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message is too long")
        String message,

        @Size(max = 12, message = "Choose up to 12 communities")
        List<@NotBlank @Size(max = 48) String> communities,

        @AssertTrue(message = "Please acknowledge the privacy notice")
        boolean privacyAccepted,

        @Size(max = 200)
        String website
) {
}
