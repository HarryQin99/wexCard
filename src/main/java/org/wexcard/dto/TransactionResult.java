package org.wexcard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResult(
    UUID id,
    String description,
    LocalDate transactionDate,
    long amountInCents,
    String currency,
    BigDecimal exchangeRate,
    Long convertedAmountInCents
) {}
