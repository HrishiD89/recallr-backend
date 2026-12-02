package com.recallr.domain.content.extraction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Runs page extractors in order of preference and returns the first result with
 * meaningful text, tagged with which extractor produced it.
 */
@Service
public class ArticleExtractor {

    private static final Logger log = LoggerFactory.getLogger(ArticleExtractor.class);

    private final List<TextExtractor> extractors;

    public ArticleExtractor(JsoupExtractor jsoup,
                            JinaExtractor jina,
                            TinyfishExtractor tinyfish) {
        this.extractors = List.of(jsoup, jina, tinyfish);
    }

    public ExtractionResult extractWithSource(String url) {
        for (TextExtractor extractor : extractors) {
            try {
                String text = extractor.extract(url);
                if (text != null && text.trim().length() > 50) {
                    log.info("Successfully extracted content using: {}", extractor.name());
                    return new ExtractionResult(text, extractor.name());
                }
            } catch (Exception e) {
                // If an extractor fails, log it and let the loop proceed to the next fallback
                log.warn("Scraper {} failed for url={}. Error: {}", extractor.name(), url, e.getMessage());
            }
        }
        log.error("All extraction strategies failed for url={}", url);
        return new ExtractionResult("", "NONE");
    }
}