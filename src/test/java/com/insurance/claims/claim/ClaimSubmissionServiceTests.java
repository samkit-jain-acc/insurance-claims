package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimsOfficerRepository;
import com.insurance.claims.claim.service.ClaimService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimSubmissionServiceTests {

    @Mock
    ClaimRepository claimRepository;

    @Mock
    ClaimsOfficerRepository claimsOfficerRepository;

    @InjectMocks
    ClaimService claimService;

    @Test
    void submitsClaimWithSubmittedStatus() {
        when(claimRepository.save(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubmitClaimRequest request = new SubmitClaimRequest(
            "SG",
            "SGD",
            ClaimType.MOTOR,
            LocalDate.now().minusDays(1),
            "Vehicle collision at an intersection",
            new BigDecimal("12500.1234"),
            new BigDecimal("11800.5000")
        );

        ClaimResponse response = claimService.submit(request, "claimant-123");

        assertThat(response.claimantId()).isEqualTo("claimant-123");
        assertThat(response.status()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(response.claimNumber()).startsWith("CLM-");
        assertThat(response.claimedAmount()).isEqualByComparingTo("12500.1234");
    }
}