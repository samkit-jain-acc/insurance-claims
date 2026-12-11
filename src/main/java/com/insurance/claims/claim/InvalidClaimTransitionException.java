package com.insurance.claims.claim;

import java.util.UUID;

public class InvalidClaimTransitionException extends RuntimeException {

    public InvalidClaimTransitionException(UUID claimId, ClaimStatus from, ClaimStatus to) {
        super("Invalid claim transition for " + claimId + ": " + from + " -> " + to);
    }
}
