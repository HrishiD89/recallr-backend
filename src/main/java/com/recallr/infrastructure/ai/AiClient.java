package com.recallr.infrastructure.ai;

import java.util.List;

public interface AiClient {

    float[] embed(String text);

    /** @param modelKey a key from {@code ai.chat-models} */
    String chat(String modelKey, List<AiMessage> messages);
}
