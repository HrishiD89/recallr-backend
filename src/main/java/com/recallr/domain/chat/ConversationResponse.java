package com.recallr.domain.chat;

import java.time.Instant;
import java.util.List;

public record ConversationResponse(
        Long id,
        String title,
        ChatMode mode,
        ChatStyle style,
        String modelKey,
        List<Long> contentIds,
        Instant updatedAt
) {
}
