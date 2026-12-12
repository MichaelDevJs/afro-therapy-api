package com.afrotherapy.contact;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name is too long")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 254, message = "Email is too long")
        String email,

        @Size(max = 160, message = "Company or artist name is too long")
        String organisation,

        @NotBlank(message = "Enquiry category is required")
        @Size(max = 40)
        String category,

        @NotBlank(message = "Subject is required")
        @Size(max = 160, message = "Subject is too long")
        String subject,

        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message is too long")
        String message,

        @AssertTrue(message = "Please acknowledge the privacy notice")
        boolean privacyAccepted,

        @Size(max = 200)
        String website
) {
}
