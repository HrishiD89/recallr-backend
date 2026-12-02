package com.recallr.domain.content.extraction;

import com.recallr.domain.content.OutboundUrlGuard;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Component
public class JinaExtractor implements TextExtractor {

    private static final Duration BLOCK_TIMEOUT = Duration.ofSeconds(20);

    private final WebClient.Builder webClientBuilder;
    private final OutboundUrlGuard urlGuard;
    private final String apiKey;

    public JinaExtractor(WebClient.Builder webClientBuilder,
                                  OutboundUrlGuard urlGuard,
                                  @Value("${jina.api.key:}") String apiKey) {
        this.webClientBuilder = webClientBuilder;
        this.urlGuard = urlGuard;
        this.apiKey = apiKey;
    }

    @Override
    public String extract(String url) throws Exception {
        urlGuard.validate(url);

        WebClient.Builder builder = webClientBuilder.clone()
                .baseUrl("https://r.jina.ai");

        if (apiKey != null && !apiKey.trim().isEmpty()) {
            builder.defaultHeader("Authorization", "Bearer " + apiKey);
        }

        WebClient client = builder.build();

        // Perform HTTP GET request to r.jina.ai/<url>
        return client.get()
                .uri("/" + url)
                .retrieve()
                .bodyToMono(String.class)
                .block(BLOCK_TIMEOUT); // bounded wait: an unbounded block() leaks a thread
    }

    @Override
    public String name() {
        return "JINA_READER";
    }
}