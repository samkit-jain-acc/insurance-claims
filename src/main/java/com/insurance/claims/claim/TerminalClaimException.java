package com.insurance.claims.claim;

import java.util.UUID;

public class TerminalClaimException extends RuntimeException {

    public TerminalClaimException(UUID claimId, ClaimStatus status) {
        super("Claim " + claimId + " is terminal in status " + status);
    }
}
