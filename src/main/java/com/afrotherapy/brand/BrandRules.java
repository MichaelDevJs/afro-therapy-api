package com.afrotherapy.brand;

import java.util.Set;

final class BrandRules {

    static final Set<String> CATEGORIES = Set.of(
            "FOOD_AND_DRINK",
            "FASHION",
            "BEAUTY",
            "MUSIC",
            "MEDIA",
            "WELLNESS",
            "TECHNOLOGY",
            "HOME",
            "ART_AND_DESIGN",
            "OTHER"
    );

    static final Set<String> PARTICIPATION = Set.of(
            "PHYSICAL_SHOWCASE",
            "DIGITAL_SCREEN",
            "COMMERCIAL_PARTNERSHIP"
    );

    static final Set<String> ATTENDANCE = Set.of("YES", "NO", "UNSURE");

    static final Set<String> STATUSES = Set.of(
            "PENDING_REVIEW",
            "SHORTLISTED",
            "PHYSICAL_SHOWCASE_SELECTED",
            "DIGITAL_RECOGNITION_SELECTED",
            "COMMERCIAL_PARTNER",
            "DECLINED"
    );

    static final Set<String> PUBLISHABLE = Set.of(
            "PHYSICAL_SHOWCASE_SELECTED",
            "DIGITAL_RECOGNITION_SELECTED",
            "COMMERCIAL_PARTNER"
    );

    static final int MAX_PRODUCTS = 6;
    static final long MAX_BYTES = 5L * 1024 * 1024;

    private BrandRules() {
    }

    static boolean publishable(String status) {
        return PUBLISHABLE.contains(status);
    }
}
