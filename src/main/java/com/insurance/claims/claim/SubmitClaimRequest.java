package com.insurance.claims.claim;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record SubmitClaimRequest(
    @NotNull ClaimMarket market,
    @NotNull ClaimType claimType,
    @NotNull @PastOrPresent LocalDate incidentDate,
    @NotBlank @Size(max = 200) String incidentLocation,
    @NotBlank @Size(min = 20, max = 4000) String description
) {
}
