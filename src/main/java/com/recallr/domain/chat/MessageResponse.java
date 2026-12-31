package com.recallr.domain.chat;

import com.recallr.domain.rag.RagSourceDTO;

import java.time.Instant;
import java.util.List;

public record MessageResponse(
        Long id,
        MessageRole role,
        String content,
        List<RagSourceDTO> sources,
        String modelKey,
        Instant createdAt
) {
    static MessageResponse from(ChatMessage m) {
        return new MessageResponse(m.getId(), m.getRole(), m.getContent(), m.getSources(),
                m.getModelKey(), m.getCreatedAt());
    }
}
