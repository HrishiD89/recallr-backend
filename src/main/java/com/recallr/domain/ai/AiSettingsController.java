package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import com.recallr.domain.auth.UserRepository;
import com.recallr.infrastructure.ai.OwnKeyClient;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Every change returns the new settings. */
@RestController
@RequestMapping("/api/v1/ai")
public class AiSettingsController {

    private final OwnModelService ownModels;
    private final UserRepository userRepository;

    public AiSettingsController(OwnModelService ownModels, UserRepository userRepository) {
        this.ownModels = ownModels;
        this.userRepository = userRepository;
    }

    @GetMapping("/settings")
    public AiSettingsResponse settings(Authentication auth) {
        return ownModels.settings(currentUser(auth));
    }

    @PutMapping("/keys/{provider}")
    public AiSettingsResponse saveKey(@PathVariable String provider,
                                      @Valid @RequestBody ApiKeyRequest request, Authentication auth) {
        User user = currentUser(auth);
        ownModels.saveKey(provider, request.apiKey(), user);
        return ownModels.settings(user);
    }

    @DeleteMapping("/keys/{provider}")
    public AiSettingsResponse deleteKey(@PathVariable String provider, Authentication auth) {
        User user = currentUser(auth);
        ownModels.deleteKey(provider, user);
        return ownModels.settings(user);
    }

    @GetMapping("/providers/{provider}/models")
    public List<OwnKeyClient.ModelInfo> models(@PathVariable String provider, Authentication auth) {
        return ownModels.models(provider, currentUser(auth));
    }

    @PostMapping("/favorites")
    public AiSettingsResponse addFavorite(@Valid @RequestBody FavoriteRequest request, Authentication auth) {
        User user = currentUser(auth);
        ownModels.addFavorite(request, user);
        return ownModels.settings(user);
    }

    @DeleteMapping("/favorites/{id}")
    public AiSettingsResponse deleteFavorite(@PathVariable Long id, Authentication auth) {
        User user = currentUser(auth);
        ownModels.deleteFavorite(id, user);
        return ownModels.settings(user);
    }

    private User currentUser(Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized"));
    }
}
