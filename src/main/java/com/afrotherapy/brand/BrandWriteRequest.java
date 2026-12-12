package com.afrotherapy.brand;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BrandWriteRequest(
        @NotBlank(message = "Enter the brand name") @Size(max = 120, message = "Use 120 characters or fewer") String brandName,
        @NotBlank(message = "Enter the founder name") @Size(max = 120, message = "Use 120 characters or fewer") String founderName,
        @NotBlank(message = "Enter a business email") @Size(max = 254, message = "Use 254 characters or fewer") String email,
        @NotBlank(message = "Enter a city") @Size(max = 80, message = "Use 80 characters or fewer") String city,
        @NotBlank(message = "Enter a country") @Size(max = 80, message = "Use 80 characters or fewer") String country,
        @NotBlank(message = "Choose a category") String category,
        @Size(max = 300, message = "Use 300 characters or fewer") String websiteUrl,
        @Size(max = 300, message = "Use 300 characters or fewer") String instagramUrl,
        @Size(max = 300, message = "Use 300 characters or fewer") String tiktokUrl,
        @NotBlank(message = "Describe the brand") @Size(max = 2000, message = "Use 2000 characters or fewer") String description,
        @NotBlank(message = "Choose a participation type") String participationType,
        @NotBlank(message = "Say whether the brand can attend") String attendance,
        @NotNull(message = "Confirm the Black-owned declaration") Boolean blackOwnedDeclared,
        @NotNull(message = "Confirm permission to display the materials") Boolean displayPermission,
        @NotNull(message = "Acknowledge the privacy notice") Boolean privacyAccepted,
        @NotBlank(message = "Choose a status") String status,
        @NotNull(message = "Choose whether to publish") Boolean published,
        @Size(max = 80, message = "Use 80 characters or fewer") String exhibitionSpot,
        List<@Size(max = 80, message = "Use 80 characters or fewer") String> eventIds
) {
}
