package com.recallr.domain.chat;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Used to create and to change a chat: a null field keeps its default or current value. */
public record ConversationRequest(
        @Size(min = 1, max = 200)
        String title,

        ChatMode mode,

        ChatStyle style,

        String modelKey,

        // Empty means the whole library.
        @Size(max = 50)
        List<@NotNull Long> contentIds
) {
}
