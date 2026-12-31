package com.recallr.domain.chat;

import com.recallr.domain.rag.RagSourceDTO;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(generator = "tsid")
    @GenericGenerator(name = "tsid", type = com.recallr.common.util.TsidGenerator.class)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MessageRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<RagSourceDTO> sources = List.of();

    // The model that wrote it; null for user messages and "not found" replies.
    @Column(name = "model_key")
    private String modelKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ChatMessage(Conversation conversation, MessageRole role, String content,
                       List<RagSourceDTO> sources, String modelKey) {
        this.conversation = conversation;
        this.role = role;
        this.content = content;
        this.sources = sources;
        this.modelKey = modelKey;
    }
}
