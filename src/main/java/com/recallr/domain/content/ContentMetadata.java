package com.recallr.domain.content;

public record ContentMetadata(
        ContentType type,
        String embedUrl,
        String title,
        String thumbnail,
        String author,
        String description
) {
    // Scraped metadata can exceed the contents column widths; clip instead of failing the insert.
    public ContentMetadata {
        title = truncate(title, 512);
        author = truncate(author, 512);
        description = truncate(description, 2048);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
