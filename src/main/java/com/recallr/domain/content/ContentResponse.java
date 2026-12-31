package com.recallr.domain.content;

import java.time.Instant;

public record ContentResponse(
        Long id,
        String url,
        String embedUrl,
        String title,
        String thumbnailUrl,
        ContentType type,
        ProcessingStatus processingStatus,
        boolean read,
        Instant createdAt,
        String author,
        String description,
        Integer wordCount
) {
}