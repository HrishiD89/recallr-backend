package com.recallr.domain.chat;

import java.util.List;

public record ChatModelResponse(
        String key,
        String label,
        // Modes that use this model unless the user picks another.
        List<ChatMode> defaultFor,
        // Runs on the user's own API key, so it does not use the daily limit.
        boolean ownKey
) {
}
