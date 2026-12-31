package com.recallr.domain.rag;

public record RagSourceDTO(
        int number,
        Long contentId,
        String title,
        String url,
        Integer chunkIndex,
        Double distance
) {
}