package org.wexcard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
    UUID id,
    String description,
    LocalDate transactionDate,
    long originalAmountInCents,
    String currency,
    BigDecimal exchangeRate,
    Long convertedAmountInCents
) {}
