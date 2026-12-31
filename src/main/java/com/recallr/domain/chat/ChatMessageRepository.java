package com.recallr.domain.chat;

import com.recallr.domain.auth.User;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    /** Newest first; pass Long.MAX_VALUE to start from the latest message. */
    List<ChatMessage> findByConversationIdAndIdLessThanOrderByIdDesc(Long conversationId, Long before, Limit limit);

    Optional<ChatMessage> findByIdAndConversationUserAndRole(Long id, User user, MessageRole role);
}
