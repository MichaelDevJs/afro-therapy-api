package com.afrotherapy.music;

import java.util.Set;

/**
 * Community ids shared with the website catalogue in AT-Frontend/lib/communities.js.
 */
public final class CommunityCatalog {

    public static final Set<String> IDS = Set.of(
            "west-therapy",
            "south-therapy",
            "east-therapy",
            "afro-electronic-therapy",
            "francophone-therapy",
            "lusophone-therapy",
            "brasil-therapy",
            "caribbean-therapy",
            "jamaican-therapy",
            "soul-therapy",
            "take-me-back-therapy",
            "uk-therapy",
            "us-therapy",
            "afro-europe-therapy",
            "made-in-germany"
    );

    private CommunityCatalog() {
    }

    public static boolean known(String id) {
        return id != null && IDS.contains(id);
    }
}
