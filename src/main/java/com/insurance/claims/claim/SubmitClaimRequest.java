package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record SubmitClaimRequest(
    @NotBlank @Size(max = 20) String market,
    @NotBlank @Size(min = 3, max = 3) String currency,
    @NotNull ClaimType claimType,
    @NotNull @PastOrPresent LocalDate incidentDate,
    @NotBlank @Size(min = 20, max = 4000) String description,
    @NotNull @DecimalMin(value = "0.01") BigDecimal claimedAmount,
    @NotNull @DecimalMin(value = "0.00") BigDecimal estimatedLiability
) {
}