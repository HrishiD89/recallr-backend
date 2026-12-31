package com.recallr.domain.content;

import com.recallr.domain.content.extraction.ExtractionResult;
import com.recallr.event.ContentCreatedEvent;

import com.recallr.domain.auth.User;

import com.recallr.domain.rag.ChunkEmbeddingService;
import com.recallr.domain.quota.QuotaService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
public class ContentService {

    private final ContentRepository contentRepository;
    private final ExtractedDocumentRepository extractedDocumentRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ContentMetadataResolver resolver;
    private final TextExtractionService textExtractor;
    private final ChunkEmbeddingService chunkEmbeddingService;
    private final ApplicationEventPublisher eventPublisher;
    private final QuotaService quotaService;

    public ContentService(ContentRepository contentRepository,
                                    ExtractedDocumentRepository extractedDocumentRepository,
                                    JdbcTemplate jdbcTemplate,
                                    ContentMetadataResolver resolver,
                                    TextExtractionService textExtractor,
                                    ChunkEmbeddingService chunkEmbeddingService,
                                    ApplicationEventPublisher eventPublisher,
                                    QuotaService quotaService) {
        this.contentRepository = contentRepository;
        this.extractedDocumentRepository = extractedDocumentRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.resolver = resolver;
        this.textExtractor = textExtractor;
        this.chunkEmbeddingService = chunkEmbeddingService;
        this.eventPublisher = eventPublisher;
        this.quotaService = quotaService;
    }

    @Transactional
    public ContentResponse save(ContentRequest request, User user) {
        quotaService.checkAndIncrementBookmarkLimit(user);

        Optional<Content> existingOpt = contentRepository.findByUrlAndUser(request.url(), user);
        if (existingOpt.isPresent()) {
            Content existing = existingOpt.get();
            if (existing.getProcessingStatus() != ProcessingStatus.READY) {
                // Not ready -> retry embedding
                String rawText = extractedDocumentRepository.findFirstByContentIdOrderByCreatedAtDesc(existing.getId())
                        .map(ExtractedDocument::getRawText)
                        .orElse("");
                String extractedVia = extractedDocumentRepository.findFirstByContentIdOrderByCreatedAtDesc(existing.getId())
                        .map(ExtractedDocument::getExtractedVia)
                        .orElse("NONE");
                
                eventPublisher.publishEvent(new ContentCreatedEvent(
                        existing.getId(),
                        rawText,
                        extractedVia,
                        user.getId()
                ));
            }
            return toDTO(existing);
        }

        ContentMetadata meta = resolver.resolve(request.url());
        Content content = new Content();
        content.setUrl(request.url());
        content.setEmbedUrl(meta.embedUrl());
        content.setThumbnailUrl(meta.thumbnail());
        content.setTitle(meta.title());
        content.setType(meta.type());
        content.setAuthor(meta.author());
        content.setDescription(meta.description());
        content.setUser(user);

        Content saved = contentRepository.save(content);

        ExtractionResult extraction = textExtractor.extract(request.url(), meta.type());

        eventPublisher.publishEvent(new ContentCreatedEvent(
                saved.getId(),
                extraction.text(),
                extraction.extractedVia(),
                user.getId()
        ));

        return toDTO(saved);
    }

    /** Saves text written in chat as a library item, so later questions can search and cite it. */
    @Transactional
    public ContentResponse saveNote(String title, String text, User user) {
        quotaService.checkAndIncrementBookmarkLimit(user);

        Content note = new Content();
        note.setTitle(title);
        note.setDescription(text);
        note.setType(ContentType.NOTE);
        note.setUser(user);
        Content saved = contentRepository.save(note);

        eventPublisher.publishEvent(new ContentCreatedEvent(saved.getId(), text, "CHAT", user.getId()));
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<ContentResponse> findAll(User user) {
        return contentRepository
                .findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContentResponse findById(Long id, User user) {
        Content content = contentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Content not found"));
        return toDTO(content);
    }

    @Transactional
    public void delete(Long id, User user) {
        Content content = contentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Content not found"));

        jdbcTemplate.update("DELETE FROM content_chunks WHERE content_id = ?", id);
        extractedDocumentRepository.findFirstByContentIdOrderByCreatedAtDesc(id)
                .ifPresent(extractedDocumentRepository::delete);
        contentRepository.delete(content);
    }

    @Transactional
    public ContentResponse toggleRead(Long id, User user) {
        Content content = contentRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Content not found"));
        content.setRead(!content.isRead());
        contentRepository.save(content);
        return toDTO(content);
    }

    private ContentResponse toDTO(Content c) {
        return new ContentResponse(
                c.getId(),
                c.getUrl(),
                c.getEmbedUrl(),
                c.getTitle(),
                c.getThumbnailUrl(),
                c.getType(),
                c.getProcessingStatus(),
                c.isRead(),
                // Stored without a zone, in server time. Browsers need the exact moment.
                c.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant(),
                c.getAuthor(),
                c.getDescription(),
                c.getWordCount()
        );
    }

}
