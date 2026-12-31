package com.recallr.infrastructure.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OwnKeyClientTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final OwnKeyClient client = new OwnKeyClient(builder.build());

    private AiProperties.Provider provider(String key) {
        AiProperties.Provider p = new AiProperties.Provider();
        p.setKey(key);
        p.setLabel("Vendor");
        p.setBaseUrl("https://" + key + ".test/v1");
        p.setCheckPath("/models");
        return p;
    }

    @Test
    void sendsTheUsersKeyAndOnlyTheFieldsTheProviderKnows() {
        String reply = "{\"choices\":[{\"message\":{\"content\":\"hi\"}}]}";
        server.expect(requestTo("https://openai.test/v1/chat/completions"))
                .andExpect(header("Authorization", "Bearer mine"))
                .andExpect(jsonPath("$.model").value("gpt"))
                .andExpect(jsonPath("$.provider").doesNotExist())
                .andExpect(jsonPath("$.max_tokens").doesNotExist())
                .andRespond(withSuccess(reply, MediaType.APPLICATION_JSON));
        assertEquals("hi", client.chat(provider("openai"), "mine", "gpt", List.of(AiMessage.user("q"))));

        server.reset();
        server.expect(requestTo("https://openrouter.test/v1/chat/completions"))
                .andExpect(jsonPath("$.provider.data_collection").value("deny"))
                .andRespond(withSuccess(reply, MediaType.APPLICATION_JSON));
        client.chat(provider("openrouter"), "mine", "m", List.of(AiMessage.user("q")));
    }

    @Test
    void listsOnlyChatModels() {
        server.expect(requestTo("https://google.test/v1/models")).andRespond(withSuccess("""
                {"data":[{"id":"models/gemini-x","display_name":"Gemini X"},{"id":"gpt-y"},
                         {"id":"z/a","name":"Z: A"},{"id":"text-embedding-3"}]}""", MediaType.APPLICATION_JSON));
        assertEquals(List.of(
                new OwnKeyClient.ModelInfo("gemini-x", "Gemini X"),
                new OwnKeyClient.ModelInfo("gpt-y", "gpt-y"),
                new OwnKeyClient.ModelInfo("z/a", "Z: A")), client.models(provider("google"), "k"));
    }

    @Test
    void neverAnswersWith401BecauseTheAppWouldSignTheUserOut() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertStatus(400, () -> client.checkKey(provider("openai"), "bad"));

        server.reset();
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertStatus(502, () -> client.chat(provider("openai"), "bad", "gpt", List.of()));
    }

    private void assertStatus(int status, org.junit.jupiter.api.function.Executable call) {
        assertEquals(status, assertThrows(ResponseStatusException.class, call).getStatusCode().value());
    }
}
