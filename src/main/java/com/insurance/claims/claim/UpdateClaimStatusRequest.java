package com.insurance.claims.claim;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateClaimStatusRequest(
    @NotNull ClaimStatus status,
    @Size(max = 1000) String reason,
    @Size(max = 100) String actorId
) {
}
