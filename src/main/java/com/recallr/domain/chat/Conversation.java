package com.recallr.domain.chat;

import com.recallr.domain.auth.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "conversations")
public class Conversation {

    static final String DEFAULT_TITLE = "New chat";

    @Id
    @GeneratedValue(generator = "tsid")
    @GenericGenerator(name = "tsid", type = com.recallr.common.util.TsidGenerator.class)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 200)
    private String title = DEFAULT_TITLE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ChatMode mode = ChatMode.LIBRARY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ChatStyle style = ChatStyle.NORMAL;

    // Null means the mode's default model.
    @Column(name = "model_key")
    private String modelKey;

    // Empty means the whole library.
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "content_ids", nullable = false)
    private List<Long> contentIds = List.of();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    // Time of the last message, not of the last settings change.
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = createdAt;
}
