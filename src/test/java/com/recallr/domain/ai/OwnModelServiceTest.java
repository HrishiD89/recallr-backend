package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import com.recallr.infrastructure.ai.AiMessage;
import com.recallr.infrastructure.ai.AiProperties;
import com.recallr.infrastructure.ai.OwnKeyClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OwnModelServiceTest {

    private static final String KEY = "sk-secret-1234";

    private final UserAiKeyRepository keys = mock(UserAiKeyRepository.class);
    private final FavoriteModelRepository favorites = mock(FavoriteModelRepository.class);
    private final OwnKeyClient client = mock(OwnKeyClient.class);
    private final AiProperties.Provider openai = new AiProperties.Provider();
    private final User user = new User();

    private OwnModelService service(String secret) {
        openai.setKey("openai");
        openai.setLabel("OpenAI");
        AiProperties props = new AiProperties();
        props.setProviders(List.of(openai));
        props.setKeySecret(secret);
        return new OwnModelService(keys, favorites, client, props);
    }

    @Test
    void storesTheKeyEncryptedAndUsesItToChat() {
        OwnModelService service = service("a".repeat(32));
        service.saveKey("openai", " " + KEY + "\n", user);

        ArgumentCaptor<UserAiKey> saved = ArgumentCaptor.forClass(UserAiKey.class);
        verify(keys).save(saved.capture());
        assertFalse(saved.getValue().getEncryptedKey().contains("secret"));
        assertEquals("1234", saved.getValue().getHint());

        when(keys.findByUserAndProvider(user, "openai")).thenReturn(Optional.of(saved.getValue()));
        when(client.chat(openai, KEY, "gpt", List.of())).thenReturn("hi");
        FavoriteModel favorite = new FavoriteModel();
        favorite.setProvider("openai");
        favorite.setModel("gpt");
        assertEquals("hi", service.chat(favorite, List.<AiMessage>of(), user));

        // With another secret the key is unreadable: a clear message, not a crash.
        assertStatus(409, () -> service("b".repeat(32)).chat(favorite, List.of(), user));
    }

    @Test
    void doesNotSaveARejectedKey() {
        doThrow(new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST))
                .when(client).checkKey(any(), any());
        assertStatus(400, () -> service("a".repeat(32)).saveKey("openai", KEY, user));
        verify(keys, never()).save(any());
    }

    @Test
    void isOffWithoutASecretAndRefusesAWeakOne() {
        assertFalse(service("").settings(user).available());
        assertStatus(503, () -> service("").saveKey("openai", KEY, user));
        assertThrows(IllegalStateException.class, () -> service("short"));
    }

    private void assertStatus(int status, org.junit.jupiter.api.function.Executable call) {
        assertEquals(status, assertThrows(ResponseStatusException.class, call).getStatusCode().value());
    }
}
