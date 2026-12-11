package com.insurance.claims.claim;

import java.util.UUID;

public class AdditionalInformationNotFoundException extends RuntimeException {

    public AdditionalInformationNotFoundException(UUID claimId) {
        super("No pending additional information request found for claim: " + claimId);
    }
}
