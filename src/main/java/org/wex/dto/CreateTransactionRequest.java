package org.wex.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateTransactionRequest(
    @NotBlank(message = "Description is required")
    @Size(max = 50, message = "Description must be 50 characters or fewer")
    String description,

    @NotNull(message = "Transaction date is required")
    LocalDate transactionDate,

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    Long amountInCents
) {}
