CREATE TABLE conversations (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    mode VARCHAR(16) NOT NULL,
    style VARCHAR(16) NOT NULL,
    model_key VARCHAR(64),
    -- Items this chat is limited to; empty means the whole library. An array rather than a
    -- join table so that deleting the last chosen item cannot widen the chat to everything.
    content_ids BIGINT[] NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_conversations_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_conversations_user_updated ON conversations(user_id, updated_at DESC);

CREATE TABLE chat_messages (
    id BIGINT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(16) NOT NULL,
    content TEXT NOT NULL,
    sources JSONB NOT NULL DEFAULT '[]',
    model_key VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_chat_messages_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
);

-- Ids are time-ordered, so they also give the message order.
CREATE INDEX idx_chat_messages_conversation ON chat_messages(conversation_id, id);

-- Notes keep their full text here.
ALTER TABLE contents ALTER COLUMN description TYPE TEXT;
