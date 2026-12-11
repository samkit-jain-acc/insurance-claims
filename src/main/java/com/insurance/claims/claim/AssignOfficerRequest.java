package com.insurance.claims.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AssignOfficerRequest(
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,100}$", message = "officerId must contain 3 to 100 letters, digits, underscore or hyphen")
    String officerId
) {
}
