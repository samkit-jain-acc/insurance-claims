package com.insurance.claims.claim;

import java.time.Instant;
import java.util.UUID;

public record ClaimStatusResponse(
    UUID claimId,
    String claimNumber,
    ClaimStatus status,
    Instant updatedAt,
    Long version
) {
}
