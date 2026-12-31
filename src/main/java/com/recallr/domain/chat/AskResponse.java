package com.recallr.domain.chat;

public record AskResponse(
        ConversationResponse conversation,
        MessageResponse userMessage,
        MessageResponse assistantMessage
) {
}
