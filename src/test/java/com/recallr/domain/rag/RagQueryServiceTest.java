package com.recallr.domain.rag;

import com.recallr.domain.auth.User;
import com.recallr.domain.content.Content;
import com.recallr.domain.content.ContentRepository;
import com.recallr.domain.content.ProcessingStatus;
import com.recallr.domain.quota.QuotaService;
import com.recallr.infrastructure.ai.AiClient;
import com.recallr.infrastructure.ai.AiProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RagQueryServiceTest {

    private final AiClient ai = mock(AiClient.class);
    private final RagSearchService search = mock(RagSearchService.class);
    private final QuotaService quota = mock(QuotaService.class);
    private final ContentRepository contents = mock(ContentRepository.class);
    private final RagQueryService service =
            new RagQueryService(ai, new AiProperties(), search, quota, new RagPromptBuilder(), contents);
    private final User user = new User();

    @BeforeEach
    void setUp() {
        user.setId(7L);
        when(ai.embed(any())).thenReturn(new float[]{1f});
    }

    private RagSearchResult chunk(long contentId, int index, double distance) {
        return new RagSearchResult(contentId, "Item " + contentId, "https://e.com/" + contentId, index, "text", distance);
    }

    private RagQueryResponse askLibrary(String modelAnswer) {
        // Source 1 and 3 are chunks of item 10; Source 2 is item 20.
        when(search.search(eq(7L), any(), anyInt()))
                .thenReturn(List.of(chunk(10, 0, 0.1), chunk(20, 0, 0.2), chunk(10, 1, 0.3)));
        when(ai.chat(any(), any())).thenReturn(modelAnswer);
        return service.query(new RagQueryRequest("q", null, null), user);
    }

    @Test
    void numbersMatchSourcesInOrderOfAppearance() {
        RagQueryResponse res = askLibrary("B [Source 2]. A [Source 3][Source 1].");

        assertEquals("B [1]. A [2].", res.answer());
        assertEquals(List.of(1, 2), res.sources().stream().map(RagSourceDTO::number).toList());
        assertEquals(List.of(20L, 10L), res.sources().stream().map(RagSourceDTO::contentId).toList());
        assertEquals(0, res.sources().get(1).chunkIndex(), "closest cited chunk represents the item");
    }

    @Test
    void splitsCombinedMarkersAndDropsUnknownSources() {
        RagQueryResponse res = askLibrary("Both [Source 1, Source 2]. Bogus [Source 9][Source 99999999999].");

        assertEquals("Both [1][2]. Bogus .", res.answer());
        assertEquals(2, res.sources().size());
    }

    @Test
    void acceptsShortMarkersButLeavesCodeAlone() {
        RagQueryResponse res = askLibrary("True [3][2]. Use arr[1], [1, 2] or [50].");

        assertEquals("True [1][2]. Use arr[1], [1, 2] or [50].", res.answer());
        assertEquals(List.of(10L, 20L), res.sources().stream().map(RagSourceDTO::contentId).toList());
    }

    @Test
    void itemQuestionSearchesOnlyThatItemWithoutDistanceCutoff() {
        Content item = new Content();
        item.setProcessingStatus(ProcessingStatus.READY);
        when(contents.findByIdInAndUser(List.of(10L), user)).thenReturn(List.of(item));
        when(search.searchItems(eq(7L), eq(List.of(10L)), any(), anyInt())).thenReturn(List.of(chunk(10, 0, 0.9)));
        when(ai.chat(any(), any())).thenReturn("Yes [Source 1].");

        assertEquals("Yes [1].", service.query(new RagQueryRequest("q", null, 10L), user).answer());
        verify(search, never()).search(any(), any(), anyInt());
    }

    @Test
    void itemNotOwnedOrNotReadyIsRejectedWithoutUsingQuota() {
        when(contents.findByIdInAndUser(List.of(1L), user)).thenReturn(List.of());
        Content pending = new Content();
        pending.setProcessingStatus(ProcessingStatus.PENDING);
        when(contents.findByIdInAndUser(List.of(2L), user)).thenReturn(List.of(pending));

        assertEquals(404, statusFor(1L));
        assertEquals(409, statusFor(2L));
        verifyNoInteractions(quota, ai);
    }

    private int statusFor(Long contentId) {
        return assertThrows(ResponseStatusException.class,
                () -> service.query(new RagQueryRequest("q", null, contentId), user)).getStatusCode().value();
    }
}
