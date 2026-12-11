package com.insurance.claims.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestAdditionalInformation(
    @NotBlank @Size(min = 10, max = 4000) String requestDetails,
    @Size(max = 100) String requestedBy
) {
}
