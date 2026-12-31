package com.recallr.infrastructure.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenRouterClientTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://or.test");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final AiProperties props = new AiProperties();
    private final OpenRouterClient client = new OpenRouterClient(props, builder.build());

    @BeforeEach
    void setUp() {
        AiProperties.ChatModel pinned = new AiProperties.ChatModel();
        pinned.setKey("fast");
        pinned.setModel("vendor/fast");
        pinned.setProvider("host-a");
        props.setChatModels(List.of(pinned));
        props.getEmbedding().setModel("vendor/embed");
    }

    @Test
    void sendsTheModelBehindTheKeyAndPinsItsProvider() {
        server.expect(requestTo("https://or.test/chat/completions"))
                .andExpect(jsonPath("$.model").value("vendor/fast"))
                .andExpect(jsonPath("$.provider.order[0]").value("host-a"))
                .andExpect(jsonPath("$.provider.allow_fallbacks").value(false))
                .andExpect(jsonPath("$.provider.data_collection").value("deny"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"hi\"}}]}", MediaType.APPLICATION_JSON));

        assertEquals("hi", client.chat("fast", List.of(AiMessage.user("q"))));
        server.verify();
    }

    @Test
    void reportsUpstreamFailuresWithoutLeakingDetails() {
        for (String body : List.of(
                "{\"error\":{\"message\":\"secret detail\"}}",
                "{\"choices\":[{\"error\":{\"message\":\"secret detail\"}}]}",
                "{\"choices\":[{\"message\":{\"content\":null}}]}")) {
            server.reset();
            server.expect(anything()).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
            assertBadGateway();
        }
        server.reset();
        server.expect(anything()).andRespond(withServerError().body("secret detail"));
        assertBadGateway();
    }

    private void assertBadGateway() {
        var e = assertThrows(ResponseStatusException.class, () -> client.chat("fast", List.of(AiMessage.user("q"))));
        assertEquals(502, e.getStatusCode().value());
        assertFalse(e.getReason().contains("secret"));
    }

    @Test
    void acceptsOnlyVectorsThatFitTheDatabase() {
        server.expect(requestTo("https://or.test/embeddings"))
                .andExpect(jsonPath("$.dimensions").value(768))
                .andExpect(jsonPath("$.provider.order").doesNotExist())
                .andRespond(withSuccess(vector(768), MediaType.APPLICATION_JSON));
        assertEquals(768, client.embed("t").length);

        server.reset();
        server.expect(anything()).andRespond(withSuccess(vector(1024), MediaType.APPLICATION_JSON));
        assertThrows(ResponseStatusException.class, () -> client.embed("t"));
    }

    private String vector(int size) {
        return "{\"data\":[{\"embedding\":" + IntStream.range(0, size).mapToObj(i -> "0.1")
                .collect(Collectors.joining(",", "[", "]")) + "}]}";
    }
}
