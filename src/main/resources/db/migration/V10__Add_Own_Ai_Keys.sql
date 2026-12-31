CREATE TABLE user_ai_keys (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL,
    -- Encrypted with AI_KEY_SECRET; the plain key is never stored.
    encrypted_key TEXT NOT NULL,
    hint VARCHAR(4) NOT NULL,
    UNIQUE (user_id, provider)
);

CREATE TABLE favorite_models (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL,
    model VARCHAR(200) NOT NULL,
    label VARCHAR(200) NOT NULL,
    UNIQUE (user_id, provider, model)
);

-- A favorite's key is "provider:model", longer than the keys in ai.properties.
ALTER TABLE conversations ALTER COLUMN model_key TYPE VARCHAR(255);
ALTER TABLE chat_messages ALTER COLUMN model_key TYPE VARCHAR(255);
