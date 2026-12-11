package com.insurance.claims.claim;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ClaimResponse(
    String reference,
    String claimantId,
    ClaimMarket market,
    ClaimType claimType,
    LocalDate incidentDate,
    String incidentLocation,
    String description,
    ClaimStatus status,
    OffsetDateTime submittedAt
) {
}
