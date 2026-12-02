package com.recallr.domain.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContentRequest(
        @NotBlank @Size(max = 2048) String url
) {}
