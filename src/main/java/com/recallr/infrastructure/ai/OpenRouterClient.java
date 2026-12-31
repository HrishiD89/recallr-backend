package com.recallr.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OpenRouterClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(OpenRouterClient.class);

    // Must match the vector(768) column in content_chunks.
    static final int EMBEDDING_DIMENSIONS = 768;
    // Reasoning models spend part of this before they write the answer.
    static final int MAX_TOKENS = 8_000;

    private final AiProperties props;
    private final RestClient restClient;

    public OpenRouterClient(AiProperties props, RestClient openRouterRestClient) {
        this.props = props;
        this.restClient = openRouterRestClient;
    }

    @Override
    public float[] embed(String text) {
        JsonNode vector = post("/embeddings", props.getEmbedding(), Map.of(
                "input", text,
                "dimensions", EMBEDDING_DIMENSIONS
        )).at("/data/0/embedding");

        if (vector.size() != EMBEDDING_DIMENSIONS) {
            throw failure("embedding has " + vector.size() + " dimensions, expected " + EMBEDDING_DIMENSIONS, null);
        }
        float[] result = new float[vector.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = vector.get(i).floatValue();
        }
        return result;
    }

    @Override
    public String chat(String modelKey, List<AiMessage> messages) {
        AiProperties.ChatModel model = props.findChatModel(modelKey)
                .orElseThrow(() -> new IllegalArgumentException("Unknown chat model: " + modelKey));

        String answer = post("/chat/completions", model, Map.of(
                "messages", messages,
                "max_tokens", MAX_TOKENS
        )).at("/choices/0/message/content").asText("");

        if (answer.isBlank() || answer.equals("null")) {
            throw failure("empty answer from " + model.getModel(), null);
        }
        return answer;
    }

    private JsonNode post(String path, AiProperties.Model model, Map<String, Object> params) {
        Map<String, Object> provider = new HashMap<>();
        // Saved content is personal: only use providers that do not keep or train on it.
        provider.put("data_collection", "deny");
        if (model.getProvider() != null && !model.getProvider().isBlank()) {
            provider.put("order", List.of(model.getProvider()));
            provider.put("allow_fallbacks", false);
        }
        Map<String, Object> body = new HashMap<>(params);
        body.put("model", model.getModel());
        body.put("provider", provider);

        JsonNode response;
        try {
            response = restClient.post().uri(path).body(body).retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            throw failure(model.getModel() + ": " + e.getMessage(), e);
        }
        // OpenRouter can report a provider failure inside a 200 response.
        if (response == null || response.hasNonNull("error") || response.at("/choices/0").hasNonNull("error")) {
            throw failure(model.getModel() + ": " + response, null);
        }
        return response;
    }

    private ResponseStatusException failure(String detail, Exception cause) {
        log.error("OpenRouter request failed: {}", detail);
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The AI model didn't answer. Try again, or pick another model.", cause);
    }
}
