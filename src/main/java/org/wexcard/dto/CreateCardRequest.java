package org.wexcard.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateCardRequest(
    @NotNull(message = "Credit limit is required")
    @Positive(message = "Credit limit must be positive")
    @Max(value = 100_000_000, message = "Credit limit must not exceed $1,000,000")
    Long creditLimitInCents
) {}
