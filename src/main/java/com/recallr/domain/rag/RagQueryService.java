package com.recallr.domain.rag;

import com.recallr.domain.chat.ChatMode;
import com.recallr.domain.chat.ChatStyle;
import com.recallr.infrastructure.ai.AiClient;
import com.recallr.infrastructure.ai.AiMessage;
import com.recallr.infrastructure.ai.AiProperties;

import com.recallr.domain.auth.User;
import com.recallr.domain.content.Content;
import com.recallr.domain.content.ContentRepository;
import com.recallr.domain.content.ProcessingStatus;
import com.recallr.domain.quota.QuotaService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class RagQueryService {

    private static final double MAX_RELEVANT_DISTANCE = 0.42;
    // [Source 1] or [Source 1, Source 3]. Models sometimes shorten it to [1], which counts too
    // unless it follows a word, as in arr[1].
    private static final String MARKER =
            "(?:\\[\\s*Source\\s+\\d+(?:\\s*,\\s*(?:Source\\s+)?\\d+)*\\s*]|(?<!\\w)\\[\\d{1,2}])";
    // One or more adjacent markers.
    private static final Pattern CITATION_PATTERN = Pattern.compile(MARKER + "(?:\\s*" + MARKER + ")*");
    private static final Pattern DIGITS_PATTERN = Pattern.compile("\\d+");

    private final AiClient aiClient;
    private final AiProperties aiProperties;
    private final RagSearchService ragSearchService;
    private final QuotaService quotaService;
    private final RagPromptBuilder promptBuilder;
    private final ContentRepository contentRepository;

    public RagQueryService(AiClient aiClient,
                           AiProperties aiProperties,
                           RagSearchService ragSearchService,
                           QuotaService quotaService,
                           RagPromptBuilder promptBuilder,
                           ContentRepository contentRepository) {
        this.aiClient = aiClient;
        this.aiProperties = aiProperties;
        this.ragSearchService = ragSearchService;
        this.quotaService = quotaService;
        this.promptBuilder = promptBuilder;
        this.contentRepository = contentRepository;
    }

    public RagQueryResponse query(RagQueryRequest request, User user) {
        List<Long> contentIds = request.contentId() == null ? List.of() : List.of(request.contentId());
        requireReadyItems(contentIds, user);

        quotaService.checkAndIncrementRagLimit(user);
        List<RagSearchResult> relevant = retrieve(request.query(), contentIds, request.effectiveTopK(), false, user);
        if (relevant.isEmpty()) {
            return notFound(contentIds);
        }

        String answer = aiClient.chat(aiProperties.getLibraryModel(), List.of(
                AiMessage.system(promptBuilder.build(ChatMode.LIBRARY, ChatStyle.NORMAL, relevant)),
                AiMessage.user(request.query())));
        return withNumberedCitations(answer, relevant);
    }

    /**
     * Finds the saved chunks closest to the text; empty contentIds searches the whole library.
     * Broad keeps weak matches, for requests about the library itself ("how do my items relate?").
     */
    public List<RagSearchResult> retrieve(String text, List<Long> contentIds, int topK, boolean broad, User user) {
        float[] embedding = aiClient.embed(text);

        // No distance cutoff for chosen items: the user already picked the sources, and broad
        // questions ("what does it argue?") are never close to any one chunk.
        return contentIds.isEmpty()
                ? ragSearchService.search(user.getId(), embedding, topK).stream()
                        .filter(m -> broad || m.distance() <= MAX_RELEVANT_DISTANCE)
                        .toList()
                : ragSearchService.searchItems(user.getId(), contentIds, embedding, topK);
    }

    public RagQueryResponse notFound(List<Long> contentIds) {
        String answer = switch (contentIds.size()) {
            case 0 -> "I could not find relevant saved content to answer this.";
            case 1 -> "This item has no saved text to answer from.";
            default -> "These items have no saved text to answer from.";
        };
        return new RagQueryResponse(answer, List.of());
    }

    public void requireReadyItems(List<Long> contentIds, User user) {
        List<Content> found = contentIds.isEmpty()
                ? List.of()
                : contentRepository.findByIdInAndUser(contentIds, user);
        if (found.size() < contentIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Content not found");
        }
        if (found.stream().anyMatch(c -> c.getProcessingStatus() != ProcessingStatus.READY)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This item isn't ready yet.");
        }
    }

    /**
     * Rewrites the model's [Source N] markers, which number chunks, to [n], which numbers
     * the returned sources. Chunks of one item share a number; unknown sources are dropped.
     */
    public RagQueryResponse withNumberedCitations(String answer, List<RagSearchResult> relevant) {
        Map<Long, RagSourceDTO> sources = new LinkedHashMap<>();

        String numbered = CITATION_PATTERN.matcher(answer).replaceAll(marker -> {
            Set<Integer> numbers = new LinkedHashSet<>();
            Matcher digits = DIGITS_PATTERN.matcher(marker.group());
            while (digits.find()) {
                if (digits.group().length() > 2) continue;
                int idx = Integer.parseInt(digits.group());
                if (idx < 1 || idx > relevant.size()) continue;

                RagSearchResult match = relevant.get(idx - 1);
                RagSourceDTO cited = sources.get(match.contentId());
                int number = cited != null ? cited.number() : sources.size() + 1;
                // Keep the closest cited chunk as the item's representative.
                if (cited == null || match.distance() < cited.distance()) {
                    sources.put(match.contentId(), new RagSourceDTO(
                            number,
                            match.contentId(),
                            match.title(),
                            match.url(),
                            match.chunkIndex(),
                            match.distance()
                    ));
                }
                numbers.add(number);
            }
            if (numbers.isEmpty() && !marker.group().contains("Source")) {
                return Matcher.quoteReplacement(marker.group()); // Not a citation after all.
            }
            return numbers.stream().map(n -> "[" + n + "]").collect(Collectors.joining());
        });

        return new RagQueryResponse(numbered.trim(), List.copyOf(sources.values()));
    }
}
