package org.wexcard.dto;

import java.util.UUID;

public record CardResponse(
    UUID id,
    long creditLimitInCents
) {}
