package com.recallr.domain.content;

import com.recallr.domain.content.extraction.ArticleExtractor;
import com.recallr.domain.content.extraction.ExtractionResult;
import com.recallr.domain.content.extraction.YoutubeTranscriptExtractor;

import org.springframework.stereotype.Service;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TextExtractionService {

    private final ArticleExtractor articleTextExtractor;
    private final YoutubeTranscriptExtractor youtubeTranscriptExtractor;

    public TextExtractionService(ArticleExtractor articleTextExtractor,
                                 YoutubeTranscriptExtractor youtubeTranscriptExtractor) {
        this.articleTextExtractor = articleTextExtractor;
        this.youtubeTranscriptExtractor = youtubeTranscriptExtractor;
    }

    private static final Pattern YOUTUBE_WATCH = Pattern.compile(
            "(?:youtube\\.com/(?:watch\\?v=|shorts/)|youtu\\.be/)([a-zA-Z0-9_-]{11})"
    );

    public ExtractionResult extract(String url, ContentType type) {
        return switch (type) {
            case YOUTUBE -> {
                Matcher m = YOUTUBE_WATCH.matcher(url);
                String text = "";
                if (m.find()) {
                    try {
                        text = youtubeTranscriptExtractor.extract(m.group(1));
                    } catch (Exception e) {
                        text = "";
                    }
                }
                yield new ExtractionResult(text, "YOUTUBE_TRANSCRIPT");
            }
            case ARTICLE -> articleTextExtractor.extractWithSource(url);
            default -> new ExtractionResult("", "NONE");
        };
    }
}