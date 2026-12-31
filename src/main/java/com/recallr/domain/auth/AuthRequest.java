package com.recallr.domain.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AuthRequest(
        @Size(min = 3, max = 10, message = "must be 3-10 characters")
        @NotBlank
        String username,

        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,20}$",
                message = "must be 8-20 characters with an uppercase letter, a lowercase letter, a number and one of @$!%*?& (no other symbols)"
        )
        String password
) {}