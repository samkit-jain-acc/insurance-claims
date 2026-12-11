package com.insurance.claims.workflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.insurance.claims.claim.AdditionalInformationNotFoundException;
import com.insurance.claims.claim.AdditionalInformationResponse;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.InvalidAdditionalInformationOperationException;
import com.insurance.claims.claim.RequestAdditionalInformation;
import com.insurance.claims.claim.SubmitAdditionalInformation;
import com.insurance.claims.claim.entity.AdditionalInformationRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimStatusHistory;
import com.insurance.claims.claim.repository.AdditionalInformationRequestRepository;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimStatusHistoryRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdditionalInformationWorkflowTests {

    @Mock ClaimRepository claimRepository;
    @Mock ClaimStatusHistoryRepository statusHistoryRepository;
    @Mock AdditionalInformationRequestRepository informationRepository;
    @InjectMocks ClaimWorkflowService workflowService;

    @Test
    void successfullyRequestsAdditionalInformation() {
        Claim claim = claim(ClaimStatus.UNDER_REVIEW, "claimant-1");
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim)).thenReturn(claim);
        when(informationRepository.saveAndFlush(any(AdditionalInformationRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        AdditionalInformationResponse response = workflowService.requestAdditionalInformation(
            claim.getId(), new RequestAdditionalInformation("Please provide the police report", "officer-1"), "officer-1");

        assertThat(response.claimStatus()).isEqualTo(ClaimStatus.MORE_INFO_REQUIRED);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.MORE_INFO_REQUIRED);
    }

    @Test
    void successfullySubmitsResponseAndReturnsToUnderReview() {
        Claim claim = claim(ClaimStatus.MORE_INFO_REQUIRED, "claimant-1");
        AdditionalInformationRequest request = new AdditionalInformationRequest(
            claim, "Please provide the police report", "officer-1");

        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(informationRepository.findPendingByClaimId(claim.getId())).thenReturn(Optional.of(request));
        when(informationRepository.saveAndFlush(request)).thenReturn(request);
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim)).thenReturn(claim);

        Claim result = workflowService.submitAdditionalInformation(
            claim.getId(), new SubmitAdditionalInformation("The police report is attached"), "claimant-1");

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        assertThat(request.getResponseDetails()).isEqualTo("The police report is attached");
    }

    @Test
    void rejectsInvalidStatusAndTerminalClaims() {
        Claim submitted = claim(ClaimStatus.SUBMITTED, "claimant-1");
        when(claimRepository.findById(submitted.getId())).thenReturn(Optional.of(submitted));
        assertThatThrownBy(() -> workflowService.requestAdditionalInformation(submitted.getId(),
            new RequestAdditionalInformation("Please provide more details", "officer-1"), "officer-1"))
            .isInstanceOf(InvalidAdditionalInformationOperationException.class);

        Claim rejected = claim(ClaimStatus.REJECTED, "claimant-1");
        when(claimRepository.findById(rejected.getId())).thenReturn(Optional.of(rejected));
        assertThatThrownBy(() -> workflowService.submitAdditionalInformation(rejected.getId(),
            new SubmitAdditionalInformation("Response details"), "claimant-1"))
            .isInstanceOf(InvalidAdditionalInformationOperationException.class);
    }

    @Test
    void rejectsMissingClaim() {
        java.util.UUID id = java.util.UUID.randomUUID();
        when(claimRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowService.requestAdditionalInformation(id,
            new RequestAdditionalInformation("Please provide more details", "officer-1"), "officer-1"))
            .isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    void rejectsEmptyRequestAndResponse() {
        Claim underReview = claim(ClaimStatus.UNDER_REVIEW, "claimant-1");
        when(claimRepository.findById(underReview.getId())).thenReturn(Optional.of(underReview));
        assertThatThrownBy(() -> workflowService.requestAdditionalInformation(underReview.getId(),
            new RequestAdditionalInformation("   ", "officer-1"), "officer-1"))
            .isInstanceOf(InvalidAdditionalInformationOperationException.class);

        Claim awaiting = claim(ClaimStatus.MORE_INFO_REQUIRED, "claimant-1");
        when(claimRepository.findById(awaiting.getId())).thenReturn(Optional.of(awaiting));
        assertThatThrownBy(() -> workflowService.submitAdditionalInformation(awaiting.getId(),
            new SubmitAdditionalInformation("  "), "claimant-1"))
            .isInstanceOf(InvalidAdditionalInformationOperationException.class);
    }

    @Test
    void rejectsMissingPendingRequestAndWrongClaimant() {
        Claim awaiting = claim(ClaimStatus.MORE_INFO_REQUIRED, "claimant-1");
        when(claimRepository.findById(awaiting.getId())).thenReturn(Optional.of(awaiting));
        when(informationRepository.findPendingByClaimId(awaiting.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowService.submitAdditionalInformation(awaiting.getId(),
            new SubmitAdditionalInformation("Complete response"), "claimant-1"))
            .isInstanceOf(AdditionalInformationNotFoundException.class);

        when(claimRepository.findById(awaiting.getId())).thenReturn(Optional.of(awaiting));
        assertThatThrownBy(() -> workflowService.submitAdditionalInformation(awaiting.getId(),
            new SubmitAdditionalInformation("Complete response"), "other-claimant"))
            .isInstanceOf(InvalidAdditionalInformationOperationException.class);
    }

    private Claim claim(ClaimStatus status, String claimantId) {
        Claim claim = new Claim("CLM-AI-" + java.util.UUID.randomUUID(), claimantId,
            ClaimType.MOTOR, "Additional information test", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("1000.0000"), new BigDecimal("900.0000"));
        claim.changeStatus(status);
        return claim;
    }
}
