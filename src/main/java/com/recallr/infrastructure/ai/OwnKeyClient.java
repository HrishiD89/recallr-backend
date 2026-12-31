package com.recallr.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Calls an AI provider with a user's own API key. */
@Service
public class OwnKeyClient {

    public record ModelInfo(String model, String label) {
    }

    private static final Logger log = LoggerFactory.getLogger(OwnKeyClient.class);
    private static final String OPENROUTER = "openrouter";
    // OpenAI and Google list these next to their chat models.
    private static final Pattern NOT_CHAT = Pattern.compile(
            "embedding|tts|whisper|transcribe|realtime|moderation|dall-e|image|imagen|veo|sora|audio");

    private final RestClient restClient;

    public OwnKeyClient(RestClient ownKeyRestClient) {
        this.restClient = ownKeyRestClient;
    }

    public void checkKey(AiProperties.Provider provider, String apiKey) {
        try {
            get(provider, provider.getCheckPath(), apiKey);
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw failure(provider, e);
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    provider.getLabel() + " didn't accept this key.");
        } catch (RestClientException e) {
            throw failure(provider, e);
        }
    }

    public List<ModelInfo> models(AiProperties.Provider provider, String apiKey) {
        List<ModelInfo> models = new ArrayList<>();
        try {
            for (JsonNode m : get(provider, "/models", apiKey).path("data")) {
                String id = m.path("id").asText().replaceFirst("^models/", "");
                if (!id.isEmpty() && !NOT_CHAT.matcher(id).find()) {
                    models.add(new ModelInfo(id, m.path("name").asText(m.path("display_name").asText(id))));
                }
            }
        } catch (RestClientException e) {
            throw failure(provider, e);
        }
        return models;
    }

    public String chat(AiProperties.Provider provider, String apiKey, String model, List<AiMessage> messages) {
        Map<String, Object> body = new HashMap<>(Map.of("model", model, "messages", messages));
        if (provider.getKey().equals(OPENROUTER)) {
            // Without a limit OpenRouter wants enough credit for the longest possible answer.
            body.put("max_tokens", OpenRouterClient.MAX_TOKENS);
            body.put("provider", Map.of("data_collection", "deny"));
        }

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(URI.create(provider.getBaseUrl() + "/chat/completions"))
                    .headers(h -> h.setBearerAuth(apiKey))
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw failure(provider, e);
        }
        String answer = response == null ? "" : response.at("/choices/0/message/content").asText("");
        if (answer.isBlank() || answer.equals("null")) {
            throw failure(provider, null);
        }
        return answer;
    }

    private JsonNode get(AiProperties.Provider provider, String path, String apiKey) {
        JsonNode body = restClient.get()
                .uri(URI.create(provider.getBaseUrl() + path))
                .headers(h -> h.setBearerAuth(apiKey))
                .retrieve()
                .body(JsonNode.class);
        if (body == null) {
            throw new RestClientException("empty response");
        }
        return body;
    }

    /** Always a 502: the app treats a 401 as "signed out". */
    private ResponseStatusException failure(AiProperties.Provider provider, RestClientException e) {
        int status = e instanceof RestClientResponseException r ? r.getStatusCode().value() : 0;
        // Not the response text: it can repeat the user's question or part of their key.
        log.warn("Own-key request to {} failed: status {}, {}", provider.getKey(), status,
                e == null ? "empty answer" : e.getClass().getSimpleName());
        String reason = switch (status) {
            case 401, 403 -> provider.getLabel() + " rejected your API key. Check it in Settings.";
            case 402, 429 -> provider.getLabel() + " says your account is out of credit or over its limit.";
            case 400, 404 -> provider.getLabel() + " refused this request. Try another model, or check your key in Settings.";
            default -> provider.getLabel() + " didn't answer. Try again, or pick another model.";
        };
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, reason);
    }
}
