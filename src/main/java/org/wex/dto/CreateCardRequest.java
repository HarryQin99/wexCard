package org.wex.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateCardRequest(
    @NotNull(message = "Credit limit is required")
    @Positive(message = "Credit limit must be positive")
    Long creditLimitInCents
) {}
