package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import com.recallr.infrastructure.ai.AiMessage;
import com.recallr.infrastructure.ai.AiProperties;
import com.recallr.infrastructure.ai.OwnKeyClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Users' own API keys and the favorite models they run with them. */
@Service
public class OwnModelService {

    private static final int MAX_FAVORITES = 20;
    // Not secret: AI_KEY_SECRET is random, so it needs no extra protection from a hidden salt.
    private static final String SALT = "726563616c6c7221";

    private final UserAiKeyRepository keys;
    private final FavoriteModelRepository favorites;
    private final OwnKeyClient client;
    private final AiProperties props;
    // AES-256-GCM. Null when AI_KEY_SECRET is not set.
    private final TextEncryptor encryptor;

    public OwnModelService(UserAiKeyRepository keys, FavoriteModelRepository favorites,
                           OwnKeyClient client, AiProperties props) {
        this.keys = keys;
        this.favorites = favorites;
        this.client = client;
        this.props = props;

        String secret = props.getKeySecret();
        if (secret == null || secret.isBlank()) {
            this.encryptor = null;
        } else if (secret.length() < 32) {
            throw new IllegalStateException("AI_KEY_SECRET must have at least 32 characters");
        } else {
            this.encryptor = Encryptors.delux(secret, SALT);
        }
    }

    public AiSettingsResponse settings(User user) {
        Map<String, String> hints = keys.findByUser(user).stream()
                .collect(Collectors.toMap(UserAiKey::getProvider, UserAiKey::getHint));
        return new AiSettingsResponse(
                encryptor != null,
                props.getProviders().stream()
                        .map(p -> new AiSettingsResponse.Provider(
                                p.getKey(), p.getLabel(), p.getKeysUrl(), hints.get(p.getKey())))
                        .toList(),
                favorites(user).stream()
                        .map(f -> new AiSettingsResponse.Favorite(
                                f.getId(), f.getProvider(), f.getModel(), f.getLabel()))
                        .toList());
    }

    public void saveKey(String providerKey, String apiKey, User user) {
        AiProperties.Provider provider = provider(providerKey);
        String plain = apiKey.trim();
        client.checkKey(provider, plain);

        UserAiKey key = keys.findByUserAndProvider(user, providerKey).orElseGet(UserAiKey::new);
        key.setUser(user);
        key.setProvider(providerKey);
        key.setEncryptedKey(encryptor.encrypt(plain));
        key.setHint(plain.substring(plain.length() - 4));
        keys.save(key);
    }

    /** Also removes the provider's favorites, which cannot work without the key. */
    @Transactional
    public void deleteKey(String providerKey, User user) {
        keys.findByUserAndProvider(user, providerKey).ifPresent(keys::delete);
        favorites.deleteByUserAndProvider(user, providerKey);
    }

    public List<OwnKeyClient.ModelInfo> models(String providerKey, User user) {
        return client.models(provider(providerKey), apiKey(providerKey, user));
    }

    public void addFavorite(FavoriteRequest request, User user) {
        apiKey(request.provider(), user);
        List<FavoriteModel> current = favorites(user);
        FavoriteModel favorite = new FavoriteModel();
        favorite.setUser(user);
        favorite.setProvider(request.provider());
        favorite.setModel(request.model());
        favorite.setLabel(request.label());
        if (current.stream().anyMatch(f -> f.key().equals(favorite.key()))) {
            return;
        }
        if (current.size() >= MAX_FAVORITES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You can have " + MAX_FAVORITES + " favorite models. Remove one first.");
        }
        favorites.save(favorite);
    }

    public void deleteFavorite(Long id, User user) {
        favorites.findByIdAndUser(id, user).ifPresent(favorites::delete);
    }

    public List<FavoriteModel> favorites(User user) {
        return favorites.findByUserOrderById(user);
    }

    public String chat(FavoriteModel favorite, List<AiMessage> messages, User user) {
        String providerKey = favorite.getProvider();
        return client.chat(provider(providerKey), apiKey(providerKey, user), favorite.getModel(), messages);
    }

    private AiProperties.Provider provider(String key) {
        if (encryptor == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Own API keys aren't set up on this server.");
        }
        return props.findProvider(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown provider"));
    }

    private String apiKey(String providerKey, User user) {
        String label = provider(providerKey).getLabel();
        UserAiKey key = keys.findByUserAndProvider(user, providerKey)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Add your " + label + " API key in Settings first."));
        try {
            return encryptor.decrypt(key.getEncryptedKey());
        } catch (IllegalStateException | IllegalArgumentException e) { // AI_KEY_SECRET was changed.
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Your saved " + label + " key can't be read any more. Add it again in Settings.");
        }
    }
}
