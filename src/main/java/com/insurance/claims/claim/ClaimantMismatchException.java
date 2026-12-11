package com.insurance.claims.claim;

public class ClaimantMismatchException extends RuntimeException {

    public ClaimantMismatchException() {
        super("Only the claimant who owns the claim may submit additional information");
    }
}
