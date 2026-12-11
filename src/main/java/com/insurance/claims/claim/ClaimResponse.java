package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ClaimResponse(
    UUID id,
    String claimNumber,
    String claimantId,
    ClaimType claimType,
    String description,
    LocalDate incidentDate,
    String market,
    String currency,
    BigDecimal claimedAmount,
    BigDecimal estimatedLiability,
    ClaimStatus status,
    String assignedOfficerId,
    Instant createdAt,
    Instant updatedAt,
    Long version
) {
}