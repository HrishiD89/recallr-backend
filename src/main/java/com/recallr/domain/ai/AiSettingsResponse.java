package com.recallr.domain.ai;

import java.util.List;

public record AiSettingsResponse(
        // False when the server has no AI_KEY_SECRET.
        boolean available,
        List<Provider> providers,
        List<Favorite> favorites
) {
    /** hint is the end of the saved key, or null without one. The key itself is never sent. */
    public record Provider(String key, String label, String keysUrl, String hint) {
    }

    public record Favorite(Long id, String provider, String model, String label) {
    }
}
