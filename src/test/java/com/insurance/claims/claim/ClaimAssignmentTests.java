package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimsOfficer;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimsOfficerRepository;
import com.insurance.claims.claim.service.ClaimService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaimAssignmentTests {

    @Mock ClaimRepository claimRepository;
    @Mock ClaimsOfficerRepository claimsOfficerRepository;
    @InjectMocks ClaimService claimService;

    @Test
    void successfullyAssignsOfficer() {
        Claim claim = claim("CLM-ASSIGN-001", ClaimStatus.SUBMITTED);
        ClaimsOfficer officer = new ClaimsOfficer("OFFICER-101", "Officer One",
            "officer.one@example.com", "APAC-MOTOR");

        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(claimsOfficerRepository.findByOfficerCode("OFFICER-101")).thenReturn(Optional.of(officer));
        when(claimRepository.saveAndFlush(any(Claim.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClaimResponse response = claimService.assignOfficer(claim.getId(),
            new AssignOfficerRequest("OFFICER-101"));

        assertThat(response.assignedOfficerId()).isEqualTo("OFFICER-101");
    }

    @Test
    void rejectsInvalidOfficer() {
        Claim claim = claim("CLM-ASSIGN-002", ClaimStatus.SUBMITTED);
        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(claimsOfficerRepository.findByOfficerCode("OFFICER-MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.assignOfficer(claim.getId(),
            new AssignOfficerRequest("OFFICER-MISSING")))
            .isInstanceOf(InvalidOfficerException.class);
    }

    @Test
    void rejectsMissingClaim() {
        UUID id = UUID.randomUUID();
        when(claimRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.assignOfficer(id,
            new AssignOfficerRequest("OFFICER-101")))
            .isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    void rejectsRejectedAndSettledClaims() {
        Claim rejected = claim("CLM-ASSIGN-003", ClaimStatus.REJECTED);
        Claim settled = claim("CLM-ASSIGN-004", ClaimStatus.SETTLED);

        when(claimRepository.findById(rejected.getId())).thenReturn(Optional.of(rejected));
        assertThatThrownBy(() -> claimService.assignOfficer(rejected.getId(),
            new AssignOfficerRequest("OFFICER-101")))
            .isInstanceOf(TerminalClaimException.class);

        when(claimRepository.findById(settled.getId())).thenReturn(Optional.of(settled));
        assertThatThrownBy(() -> claimService.assignOfficer(settled.getId(),
            new AssignOfficerRequest("OFFICER-101")))
            .isInstanceOf(TerminalClaimException.class);
    }

    @Test
    void translatesConcurrentModificationToConflict() {
        Claim claim = claim("CLM-ASSIGN-005", ClaimStatus.SUBMITTED);
        ClaimsOfficer officer = new ClaimsOfficer("OFFICER-101", "Officer One",
            "officer.one@example.com", "APAC-MOTOR");

        when(claimRepository.findById(claim.getId())).thenReturn(Optional.of(claim));
        when(claimsOfficerRepository.findByOfficerCode("OFFICER-101")).thenReturn(Optional.of(officer));
        when(claimRepository.saveAndFlush(any(Claim.class)))
            .thenThrow(new OptimisticLockingFailureException("stale claim version"));

        assertThatThrownBy(() -> claimService.assignOfficer(claim.getId(),
            new AssignOfficerRequest("OFFICER-101")))
            .isInstanceOf(ClaimConflictException.class);
    }

    private Claim claim(String number, ClaimStatus status) {
        Claim claim = new Claim(number, "claimant-1", ClaimType.MOTOR,
            "Vehicle collision description", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("1000.0000"), new BigDecimal("900.0000"));
        claim.changeStatus(status);
        return claim;
    }
}
