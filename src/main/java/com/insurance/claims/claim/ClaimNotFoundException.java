package com.insurance.claims.claim;

import java.util.UUID;

public class ClaimNotFoundException extends RuntimeException {

    public ClaimNotFoundException(UUID claimId) {
        super("Claim not found: " + claimId);
    }
}
