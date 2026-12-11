package com.insurance.claims.reporting.dto;

public record DashboardSummaryResponse(
    long totalClaims,
    long submittedClaims,
    long underReviewClaims,
    long informationRequiredClaims,
    long approvedClaims,
    long rejectedClaims,
    long settledClaims,
    long outstandingClaims
) {
}
