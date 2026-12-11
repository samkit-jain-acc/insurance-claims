package com.insurance.claims.reporting.dto;

import java.math.BigDecimal;

public record LiabilityResponse(
    String currency,
    BigDecimal estimatedLiability
) {
}
