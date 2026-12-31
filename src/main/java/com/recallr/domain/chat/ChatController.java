package com.recallr.domain.chat;

import com.recallr.domain.auth.User;
import com.recallr.domain.auth.UserRepository;
import com.recallr.domain.content.ContentResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;
    private final UserRepository userRepository;

    public ChatController(ChatService chatService, UserRepository userRepository) {
        this.chatService = chatService;
        this.userRepository = userRepository;
    }

    @GetMapping("/models")
    public ResponseEntity<List<ChatModelResponse>> models(Authentication auth) {
        return ResponseEntity.ok(chatService.models(currentUser(auth)));
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationResponse>> list(
            @RequestParam(required = false) Long contentId, Authentication auth) {
        return ResponseEntity.ok(chatService.list(contentId, currentUser(auth)));
    }

    @PostMapping("/conversations")
    public ResponseEntity<ConversationResponse> create(
            @Valid @RequestBody ConversationRequest request, Authentication auth) {
        return ResponseEntity.ok(chatService.create(request, currentUser(auth)));
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<ConversationDetail> get(
            @PathVariable Long id, @RequestParam(required = false) Long before, Authentication auth) {
        return ResponseEntity.ok(chatService.get(id, before, currentUser(auth)));
    }

    @PatchMapping("/conversations/{id}")
    public ResponseEntity<ConversationResponse> update(
            @PathVariable Long id, @Valid @RequestBody ConversationRequest request, Authentication auth) {
        return ResponseEntity.ok(chatService.update(id, request, currentUser(auth)));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        chatService.delete(id, currentUser(auth));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/conversations/{id}/messages")
    public ResponseEntity<AskResponse> ask(
            @PathVariable Long id, @Valid @RequestBody AskRequest request, Authentication auth) {
        return ResponseEntity.ok(chatService.ask(id, request.question(), currentUser(auth)));
    }

    @PostMapping("/conversations/{id}/suggestions")
    public ResponseEntity<List<String>> suggest(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(chatService.suggest(id, currentUser(auth)));
    }

    @PostMapping("/messages/{id}/note")
    public ResponseEntity<ContentResponse> saveNote(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(chatService.saveNote(id, currentUser(auth)));
    }

    private User currentUser(Authentication auth) {
        if (auth == null || auth.getName() == null || auth.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized"));
    }
}
