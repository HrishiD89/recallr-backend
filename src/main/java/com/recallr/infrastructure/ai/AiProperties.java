package com.recallr.infrastructure.ai;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
@Component
@PropertySource("classpath:ai.properties")
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private String apiKey;
    private String baseUrl;
    private Model embedding = new Model();
    private boolean reembedOnStart;
    private String libraryModel;
    private String generalModel;
    private List<ChatModel> chatModels = new ArrayList<>();
    private String keySecret;
    private List<Provider> providers = new ArrayList<>();

    @Getter
    @Setter
    public static class Model {
        private String model;
        private String provider;
    }

    @Getter
    @Setter
    public static class ChatModel extends Model {
        private String key;
        private String label;
    }

    /** A service users can add their own API key for. */
    @Getter
    @Setter
    public static class Provider {
        private String key;
        private String label;
        private String baseUrl;
        private String checkPath;
        private String keysUrl;
    }

    public Optional<Provider> findProvider(String key) {
        return providers.stream().filter(p -> p.getKey().equals(key)).findFirst();
    }

    public Optional<ChatModel> findChatModel(String key) {
        return chatModels.stream().filter(m -> m.getKey().equals(key)).findFirst();
    }

    @PostConstruct
    void validate() {
        // An unset variable arrives as the literal text "${OPENROUTER_API_KEY}".
        if (apiKey == null || apiKey.isBlank() || apiKey.startsWith("${")) {
            throw new IllegalStateException("OPENROUTER_API_KEY is not set");
        }
        for (String key : new String[]{libraryModel, generalModel}) {
            if (findChatModel(key).isEmpty()) {
                throw new IllegalStateException("Default model '" + key + "' is not in ai.chat-models");
            }
        }
    }
}
