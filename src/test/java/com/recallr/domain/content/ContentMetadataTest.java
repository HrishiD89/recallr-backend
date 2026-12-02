package com.recallr.domain.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentMetadataTest {

    @Test
    void oversizedScrapedFieldsAreClippedToColumnWidths() {
        var meta = new ContentMetadata(ContentType.ARTICLE, "https://example.com",
                "t".repeat(900), null, "a".repeat(900), "d".repeat(5000));

        assertEquals(512, meta.title().length());
        assertEquals(512, meta.author().length());
        assertEquals(2048, meta.description().length());
    }
}
