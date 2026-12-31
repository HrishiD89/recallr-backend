package com.recallr.domain.content;

import com.recallr.infrastructure.ai.AiProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Rebuilds every vector from stored text; needed once after changing ai.embedding.model. */
@Component
public class ReembedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ReembedRunner.class);

    private final AiProperties aiProperties;
    private final JdbcTemplate jdbcTemplate;
    private final ContentProcessingService processingService;

    public ReembedRunner(AiProperties aiProperties, JdbcTemplate jdbcTemplate,
                         ContentProcessingService processingService) {
        this.aiProperties = aiProperties;
        this.jdbcTemplate = jdbcTemplate;
        this.processingService = processingService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!aiProperties.isReembedOnStart()) {
            return;
        }
        // Goes by stored text, not by existing vectors, so running it again repairs failed items.
        var items = jdbcTemplate.queryForList("""
                SELECT DISTINCT d.content_id, c.user_id
                FROM extracted_documents d
                JOIN contents c ON c.id = d.content_id
                WHERE d.raw_text <> ''
                """);
        log.info("Re-embedding {} items", items.size());
        for (var item : items) {
            Long contentId = (Long) item.get("content_id");
            log.info("Re-embedded contentId={}: {}", contentId,
                    processingService.process(contentId, (Long) item.get("user_id")));
        }
    }
}
