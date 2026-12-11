package com.insurance.claims.workflow.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.InvalidClaimTransitionException;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimStatusHistoryRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ClaimWorkflowIntegrationTests {

    @Autowired ClaimWorkflowService workflowService;
    @Autowired ClaimRepository claimRepository;
    @Autowired ClaimStatusHistoryRepository statusHistoryRepository;

    @Test
    void persistsValidTransitionAndStatusHistory() {
        Claim claim = claimRepository.saveAndFlush(new Claim(
            "CLM-WORKFLOW-001", "claimant-1", ClaimType.MOTOR,
            "Workflow integration description", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("1000.0000"), new BigDecimal("900.0000")));

        Claim updated = workflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.UNDER_REVIEW, "Assessment started", "officer-1"));

        assertThat(updated.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        assertThat(statusHistoryRepository.findAll()).hasSizeGreaterThanOrEqualTo(1);
        assertThat(claimRepository.findById(claim.getId()).orElseThrow().getStatus())
            .isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void rejectsInvalidTransitionWithoutPersistenceChange() {
        Claim claim = claimRepository.saveAndFlush(new Claim(
            "CLM-WORKFLOW-002", "claimant-2", ClaimType.PROPERTY,
            "Invalid workflow description", LocalDate.now().minusDays(1),
            "AU", "AUD", new BigDecimal("1000.0000"), new BigDecimal("900.0000")));

        assertThatThrownBy(() -> workflowService.changeStatus(claim.getId(),
            new UpdateClaimStatusRequest(ClaimStatus.APPROVED, null, "officer-1")))
            .isInstanceOf(InvalidClaimTransitionException.class);

        assertThat(claimRepository.findById(claim.getId()).orElseThrow().getStatus())
            .isEqualTo(ClaimStatus.SUBMITTED);
    }
}
