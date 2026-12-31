package com.recallr.domain.chat;

import com.recallr.domain.ai.FavoriteModel;
import com.recallr.domain.ai.OwnModelService;
import com.recallr.domain.auth.User;
import com.recallr.domain.content.ContentRepository;
import com.recallr.domain.content.ContentService;
import com.recallr.domain.quota.QuotaService;
import com.recallr.domain.rag.*;
import com.recallr.infrastructure.ai.AiClient;
import com.recallr.infrastructure.ai.AiMessage;
import com.recallr.infrastructure.ai.AiProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChatServiceTest {

    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final ChatMessageRepository messages = mock(ChatMessageRepository.class);
    private final RagSearchService search = mock(RagSearchService.class);
    private final ContentRepository contents = mock(ContentRepository.class);
    private final ContentService contentService = mock(ContentService.class);
    private final QuotaService quota = mock(QuotaService.class);
    private final AiClient ai = mock(AiClient.class);
    private final AiProperties props = new AiProperties();
    private final OwnModelService own = mock(OwnModelService.class);
    private final RagPromptBuilder prompts = new RagPromptBuilder();
    private final ChatService service = new ChatService(conversations, messages,
            new RagQueryService(ai, props, search, quota, prompts, contents), prompts, ai, props, own, quota,
            contentService, new TransactionTemplate(mock(PlatformTransactionManager.class)));

    private final User user = new User();
    private final Conversation chat = new Conversation();

    @BeforeEach
    void setUp() {
        user.setId(7L);
        chat.setId(1L);
        chat.setUser(user);
        props.setChatModels(List.of(model("lib"), model("gen"), model("extra")));
        props.setLibraryModel("lib");
        props.setGeneralModel("gen");

        when(conversations.findByIdAndUser(1L, user)).thenReturn(Optional.of(chat));
        when(conversations.save(any())).thenAnswer(i -> i.getArgument(0));
        when(messages.save(any())).thenAnswer(i -> i.getArgument(0));
        when(ai.embed(any())).thenReturn(new float[]{1f});
        when(ai.chat(any(), any())).thenReturn("Because [Source 1].");
    }

    private AiProperties.ChatModel model(String key) {
        AiProperties.ChatModel m = new AiProperties.ChatModel();
        m.setKey(key);
        return m;
    }

    private RagSourceDTO source() {
        return new RagSourceDTO(1, 10L, "Item", "https://e.com", 0, 0.1);
    }

    private void libraryHas(double distance) {
        when(search.search(eq(7L), any(), anyInt())).thenReturn(
                List.of(new RagSearchResult(10L, "Item", "https://e.com", 0, "saved text", distance)));
    }

    @SuppressWarnings("unchecked")
    private List<AiMessage> sentTo(String modelKey) {
        ArgumentCaptor<List<AiMessage>> sent = ArgumentCaptor.forClass(List.class);
        verify(ai).chat(eq(modelKey), sent.capture());
        return sent.getValue();
    }

    @Test
    void savesTheTurnWithCitationsAndNamesTheChat() {
        libraryHas(0.1);

        AskResponse res = service.ask(1L, "Why?", user);

        assertEquals("Because [1].", res.assistantMessage().content());
        assertEquals(10L, res.assistantMessage().sources().get(0).contentId());
        assertEquals("Why?", res.conversation().title());
        verify(messages, times(2)).save(any());
        assertTrue(sentTo("lib").get(0).content().contains("saved text"));
    }

    @Test
    void sendsEarlierMessagesWithoutTheirCitationNumbers() {
        libraryHas(0.1);
        when(messages.findByConversationIdAndIdLessThanOrderByIdDesc(eq(1L), any(), any())).thenReturn(List.of(
                new ChatMessage(chat, MessageRole.ASSISTANT, "Old answer [1], see arr[0].", List.of(source()), "lib"),
                new ChatMessage(chat, MessageRole.USER, "Old question", List.of(), null)));

        service.ask(1L, "And then?", user);

        assertEquals(List.of(AiMessage.user("Old question"), AiMessage.assistant("Old answer, see arr[0]."),
                AiMessage.user("And then?")), sentTo("lib").subList(1, 4));
        verify(ai).embed("Old question\nOld answer [1], see arr[0].\nAnd then?");
    }

    @Test
    void savesNothingWhenTheModelFails() {
        libraryHas(0.1);
        when(ai.chat(any(), any())).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        assertThrows(ResponseStatusException.class, () -> service.ask(1L, "q", user));
        verify(messages, never()).save(any());
    }

    @Test
    void overTheDailyLimitNeverReachesTheModel() {
        doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS)).when(quota).checkAndIncrementRagLimit(user);

        var e = assertThrows(ResponseStatusException.class, () -> service.ask(1L, "q", user));

        assertEquals(429, e.getStatusCode().value());
        verifyNoInteractions(ai);
    }

    @Test
    void withNoMatchLibraryModeSaysSoAndGeneralModeStillAnswers() {
        libraryHas(0.9);
        assertTrue(service.ask(1L, "q", user).assistantMessage().content().startsWith("I could not find"));
        verify(ai, never()).chat(any(), any());

        chat.setMode(ChatMode.GENERAL);
        // The model cites a source it was never given: the marker is dropped.
        assertEquals("Because .", service.ask(1L, "q", user).assistantMessage().content());
        assertFalse(sentTo("gen").get(0).content().contains("saved text"));
    }

    @Test
    void stylesAboutTheItemsKeepWeakMatches() {
        libraryHas(0.9);
        chat.setStyle(ChatStyle.CONNECT);
        service.ask(1L, "How do my items relate?", user);
        assertTrue(sentTo("lib").get(0).content().contains("saved text"));
    }

    @Test
    void favoritesRunOnTheUsersKeyAndSkipTheDailyLimit() {
        libraryHas(0.1);
        FavoriteModel favorite = new FavoriteModel();
        favorite.setProvider("openai");
        favorite.setModel("gpt");
        when(own.favorites(user)).thenReturn(List.of(favorite));
        when(own.chat(eq(favorite), any(), eq(user))).thenReturn("Mine [Source 1].");

        AskResponse res = service.ask(1L, "q", user);
        assertEquals("Mine [1].", res.assistantMessage().content());
        assertEquals("openai:gpt", res.conversation().modelKey());
        verify(ai, never()).chat(any(), any());
        verifyNoInteractions(quota);

        // A built-in model still works and still counts.
        chat.setModelKey("extra");
        service.ask(1L, "q", user);
        verify(ai).chat(eq("extra"), any());
        verify(quota).checkAndIncrementRagLimit(user);
    }

    @Test
    void usesTheDefaultWhenTheChosenModelLeftTheConfig() {
        libraryHas(0.1);
        chat.setModelKey("retired");
        service.ask(1L, "q", user);
        sentTo("lib");
    }

    @Test
    void searchesOnlyTheChosenItems() {
        chat.setContentIds(List.of(10L, 20L));
        service.ask(1L, "q", user);
        verify(search).searchItems(eq(7L), eq(List.of(10L, 20L)), any(), anyInt());
        verify(search, never()).search(any(), any(), anyInt());
    }

    @Test
    void hidesOtherUsersChatsMessagesAndItems() {
        User other = new User();
        assertNotFound(() -> service.ask(1L, "q", other));
        assertNotFound(() -> service.get(1L, null, other));
        assertNotFound(() -> service.delete(1L, other));
        assertNotFound(() -> service.saveNote(5L, other));
        assertNotFound(() -> service.create(new ConversationRequest(null, null, null, null, List.of(99L)), user));
        verifyNoInteractions(quota, ai);
    }

    private void assertNotFound(Runnable call) {
        assertEquals(404, assertThrows(ResponseStatusException.class, call::run).getStatusCode().value());
    }

    @Test
    void suggestionsAreCleanedUp() {
        when(contentService.findAll(user)).thenReturn(List.of(new com.recallr.domain.content.ContentResponse(
                10L, null, null, "Item", null, null, null, false, null, null, null, null)));
        when(ai.chat(any(), any())).thenReturn("1. What is A?\n\n- What is B?\n3) What is C?\nExtra?");
        assertEquals(List.of("What is A?", "What is B?", "What is C?"), service.suggest(1L, user));
    }

    @Test
    void noteKeepsItsSourcesButNotTheMarkers() {
        when(messages.findByIdAndConversationUserAndRole(5L, user, MessageRole.ASSISTANT)).thenReturn(Optional.of(
                new ChatMessage(chat, MessageRole.ASSISTANT, "Because [1]. Use arr[0].", List.of(source()), "lib")));
        when(messages.findByConversationIdAndIdLessThanOrderByIdDesc(eq(1L), eq(5L), any()))
                .thenReturn(List.of(new ChatMessage(chat, MessageRole.USER, "Why?", List.of(), null)));

        service.saveNote(5L, user);

        verify(contentService).saveNote("Why?", "Because. Use arr[0].\n\nFrom:\n- Item (https://e.com)", user);
    }
}
