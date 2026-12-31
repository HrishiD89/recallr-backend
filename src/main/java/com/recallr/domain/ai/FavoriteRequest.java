package com.recallr.domain.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FavoriteRequest(
        @NotBlank String provider,
        @NotBlank @Size(max = 200) String model,
        @NotBlank @Size(max = 200) String label
) {
}
