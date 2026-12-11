package com.insurance.claims.workflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import com.insurance.claims.claim.ClaimConflictException;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.InvalidClaimTransitionException;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimStatusHistory;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimStatusHistoryRepository;
import com.insurance.claims.claim.repository.AdditionalInformationRequestRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimWorkflowServiceTests {

    @Mock ClaimRepository claimRepository;
    @Mock ClaimStatusHistoryRepository statusHistoryRepository;
    @Mock AdditionalInformationRequestRepository additionalInformationRequestRepository;
    @InjectMocks ClaimWorkflowService claimWorkflowService;

    @Test
    void allowsAllValidTransitions() {
        assertValid(ClaimStatus.SUBMITTED, ClaimStatus.UNDER_REVIEW);
        assertValid(ClaimStatus.UNDER_REVIEW, ClaimStatus.MORE_INFO_REQUIRED);
        assertValid(ClaimStatus.MORE_INFO_REQUIRED, ClaimStatus.UNDER_REVIEW);
        assertValid(ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED);
        assertValid(ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED);
        assertValid(ClaimStatus.APPROVED, ClaimStatus.SETTLED);
    }

    @Test
    void recordsHistoryAndChangesStatus() {
        Claim claim = claim(ClaimStatus.SUBMITTED);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim)).thenReturn(claim);

        Claim result = claimWorkflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.UNDER_REVIEW, null, "officer-1"));

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void rejectsInvalidTransitionsAndTerminalChanges() {
        Claim submitted = claim(ClaimStatus.SUBMITTED);
        when(claimRepository.findById(submitted.getId())).thenReturn(Optional.of(submitted));
        assertThatThrownBy(() -> claimWorkflowService.changeStatus(submitted.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.APPROVED, null, "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);

        Claim rejected = claim(ClaimStatus.REJECTED);
        when(claimRepository.findById(rejected.getId())).thenReturn(Optional.of(rejected));
        assertThatThrownBy(() -> claimWorkflowService.changeStatus(rejected.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.SETTLED, null, "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);

        Claim settled = claim(ClaimStatus.SETTLED);
        when(claimRepository.findById(settled.getId())).thenReturn(Optional.of(settled));
        assertThatThrownBy(() -> claimWorkflowService.changeStatus(settled.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.APPROVED, null, "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);
    }

    @Test
    void rejectsMissingClaim() {
        java.util.UUID id = java.util.UUID.randomUUID();
        when(claimRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimWorkflowService.changeStatus(id,
            new UpdateClaimStatusRequest(ClaimStatus.UNDER_REVIEW, null, "officer-1")))
            .isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    void rejectsSettlementBeforeApprovalAndMissingRejectionReason() {
        Claim submitted = claim(ClaimStatus.SUBMITTED);
        when(claimRepository.findById(submitted.getId())).thenReturn(Optional.of(submitted));
        assertThatThrownBy(() -> claimWorkflowService.changeStatus(submitted.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.SETTLED, null, "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);

        Claim underReview = claim(ClaimStatus.UNDER_REVIEW);
        when(claimRepository.findById(underReview.getId())).thenReturn(Optional.of(underReview));
        assertThatThrownBy(() -> claimWorkflowService.changeStatus(underReview.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.REJECTED, "  ", "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);
    }

    @Test
    void translatesConcurrentConflict() {
        Claim claim = claim(ClaimStatus.SUBMITTED);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim))
            .thenThrow(new OptimisticLockingFailureException("stale version"));

        assertThatThrownBy(() -> claimWorkflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.UNDER_REVIEW, null, "officer-1")))
            .isInstanceOf(ClaimConflictException.class);
    }

    @Test
    void approvesClaimFromUnderReview() {
        Claim claim = claim(ClaimStatus.UNDER_REVIEW);
        assertExplicitWorkflowTransition(claim, ClaimStatus.APPROVED);
    }

    @Test
    void rejectsClaimFromUnderReviewWithReason() {
        Claim claim = claim(ClaimStatus.UNDER_REVIEW);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim)).thenReturn(claim);

        Claim result = claimWorkflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.REJECTED, "Outside policy coverage", "officer-1"));

        assertThat(result.getStatus()).isEqualTo(ClaimStatus.REJECTED);
    }

    @Test
    void settlesApprovedClaim() {
        Claim claim = claim(ClaimStatus.APPROVED);
        assertExplicitWorkflowTransition(claim, ClaimStatus.SETTLED);
    }

    private void assertExplicitWorkflowTransition(Claim claim, ClaimStatus target) {
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(statusHistoryRepository.saveAndFlush(any(ClaimStatusHistory.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(claimRepository.saveAndFlush(claim)).thenReturn(claim);

        Claim result = claimWorkflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(target, null, "officer-1"));

        assertThat(result.getStatus()).isEqualTo(target);
    }

    private void assertValid(ClaimStatus from, ClaimStatus to) {
        assertThat(claimWorkflowService.isTransitionAllowed(from, to)).isTrue();
    }

    private Claim claim(ClaimStatus status) {
        Claim claim = new Claim("CLM-WF-" + java.util.UUID.randomUUID(), "claimant-1",
            ClaimType.MOTOR, "Workflow test description", java.time.LocalDate.now().minusDays(1),
            "SG", "SGD", new java.math.BigDecimal("1000.0000"), new java.math.BigDecimal("900.0000"));
        claim.changeStatus(status);
        return claim;
    }
}