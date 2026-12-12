package com.afrotherapy.waitlist;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WaitlistRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 254, message = "Email is too long")
        String email,

        @Size(max = 80, message = "First name is too long")
        String firstName,

        @NotBlank(message = "City is required")
        @Size(max = 80, message = "City is too long")
        String city,

        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country is too long")
        String country,

        @Size(max = 12, message = "Choose up to 12 sounds")
        List<@NotBlank @Size(max = 48) String> interests,

        @AssertTrue(message = "Consent is required before joining the waitlist")
        boolean consent,

        @Size(max = 200)
        String website
) {
}
