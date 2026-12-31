package com.recallr.config;

import com.recallr.infrastructure.ai.AiProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

    /**
     * A bare RestTemplate() has infinite connect and read timeouts: one slow oEmbed
     * endpoint would block the request thread indefinitely.
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
    }

    /** Separate from the RestTemplate above: a model can take far longer than 5 s to answer. */
    @Bean
    public RestClient openRouterRestClient(AiProperties props) {
        return aiClientBuilder()
                .baseUrl(props.getBaseUrl())
                .defaultHeader("Authorization", "Bearer " + props.getApiKey())
                .build();
    }

    /** For users' own API keys. Has no default key, so ours can never be sent by mistake. */
    @Bean
    public RestClient ownKeyRestClient() {
        return aiClientBuilder().build();
    }

    private RestClient.Builder aiClientBuilder() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(90));
        return RestClient.builder().requestFactory(factory);
    }
}
