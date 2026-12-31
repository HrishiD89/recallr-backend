package com.recallr.domain.chat;

import java.util.List;

/** Messages are oldest first. */
public record ConversationDetail(
        ConversationResponse conversation,
        List<MessageResponse> messages,
        boolean hasEarlier
) {
}
