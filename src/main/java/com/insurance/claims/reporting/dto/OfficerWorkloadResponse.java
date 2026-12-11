package com.insurance.claims.reporting.dto;

public record OfficerWorkloadResponse(
    String officerId,
    long assignedClaims,
    long outstandingClaims,
    long settledClaims
) {
}
