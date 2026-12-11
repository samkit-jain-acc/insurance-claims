package com.insurance.claims.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitAdditionalInformation(
    @NotBlank @Size(min = 10, max = 4000) String responseDetails
) {
}
