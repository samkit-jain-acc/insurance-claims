package com.insurance.claims.claim;

import java.util.UUID;

public class ClaimConflictException extends RuntimeException {

    public ClaimConflictException(UUID claimId) {
        super("Claim was modified concurrently: " + claimId);
    }
}
