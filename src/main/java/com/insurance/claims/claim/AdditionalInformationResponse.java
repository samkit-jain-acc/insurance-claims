package com.insurance.claims.claim;

import java.time.Instant;
import java.util.UUID;

public record AdditionalInformationResponse(
    UUID requestId,
    UUID claimId,
    String requestDetails,
    String responseDetails,
    String requestedBy,
    Instant requestedAt,
    Instant respondedAt,
    ClaimStatus claimStatus
) {
}
