package com.recallr.infrastructure.ai.gemini;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.output.Response;
import org.springframework.stereotype.Service;

@Service
public class GeminiClient implements GeminiApiClient {

    private final GeminiProperties props;
    private final ChatLanguageModel chatModel;
    private final EmbeddingModel embeddingModel;

    public GeminiClient(GeminiProperties props) {
        this.props = props;

        String genModel = (props.getGenerationModel() != null && !props.getGenerationModel().isBlank())
                ? props.getGenerationModel()
                : "gemini-1.5-flash";

        this.chatModel = GoogleAiGeminiChatModel.builder()
                .apiKey(props.getApiKey() != null ? props.getApiKey() : "")
                .modelName(bareModelName(genModel))
                .build();

        String embedModel = (props.getEmbeddingModel() != null && !props.getEmbeddingModel().isBlank())
                ? props.getEmbeddingModel()
                : "gemini-embedding-2";

        this.embeddingModel = GoogleAiEmbeddingModel.builder()
                .apiKey(props.getApiKey() != null ? props.getApiKey() : "")
                .modelName(bareModelName(embedModel))
                .outputDimensionality(props.getEmbeddingDimensions() > 0 ? props.getEmbeddingDimensions() : 768)
                .build();
    }

    /**
     * langchain4j's Google AI models add the "models/" resource prefix themselves
     * (both in the URL path and in the embedding request body), so passing
     * "models/gemini-embedding-2" produces "models/models/..." and Google rejects
     * the request with "unexpected model name format". Strip it if present.
     */
    private static String bareModelName(String modelName) {
        String trimmed = modelName.trim();
        return trimmed.startsWith("models/") ? trimmed.substring("models/".length()) : trimmed;
    }

    public GeminiProperties getProps() {
        return props;
    }

    @Override
    public float[] embedText(String text) {
        Response<Embedding> response = embeddingModel.embed(text);
        return response.content().vector();
    }

    @Override
    public String generateAnswer(String prompt) {
        return chatModel.generate(prompt);
    }
}