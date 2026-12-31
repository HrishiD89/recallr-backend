package com.recallr.domain.ai;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ApiKeyRequest(
        @NotNull
        @Pattern(regexp = "\\s*[\\x21-\\x7E]{10,500}\\s*", message = "doesn't look like a valid key")
        String apiKey
) {
    @Override
    public String toString() {
        return "ApiKeyRequest[hidden]"; // Keeps the key out of logs.
    }
}
