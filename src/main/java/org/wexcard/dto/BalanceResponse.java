package org.wexcard.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BalanceResponse(
    UUID cardId,
    long creditLimitInCents,
    long totalSpentInCents,
    long availableBalanceInCents,
    BigDecimal exchangeRate,
    BigDecimal convertedAvailableBalance
) {}
