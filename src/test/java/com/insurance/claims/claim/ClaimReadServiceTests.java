package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.service.ClaimService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ClaimReadServiceTests {

    @Autowired ClaimRepository claimRepository;
    @Autowired ClaimService claimService;

    @Test
    void retrievesExistingClaimById() {
        Claim saved = saveClaim("CLM-READ-001", "claimant-a", ClaimType.MOTOR,
            "SG", ClaimStatus.UNDER_REVIEW, "officer-a");

        ClaimResponse response = claimService.getClaim(saved.getId());

        assertThat(response.id()).isEqualTo(saved.getId());
        assertThat(response.claimNumber()).isEqualTo("CLM-READ-001");
        assertThat(response.status()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void returnsNotFoundForMissingClaim() {
        UUID missingId = UUID.randomUUID();

        assertThatThrownBy(() -> claimService.getClaim(missingId))
            .isInstanceOf(ClaimNotFoundException.class);
        assertThatThrownBy(() -> claimService.getClaimStatus(missingId))
            .isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    void tracksCurrentClaimStatus() {
        Claim saved = saveClaim("CLM-STATUS-001", "claimant-b", ClaimType.PROPERTY,
            "AU", ClaimStatus.MORE_INFO_REQUIRED, null);

        ClaimStatusResponse response = claimService.getClaimStatus(saved.getId());

        assertThat(response.claimId()).isEqualTo(saved.getId());
        assertThat(response.status()).isEqualTo(ClaimStatus.MORE_INFO_REQUIRED);
        assertThat(response.updatedAt()).isNotNull();
    }

    @Test
    void filtersClaimsAndReturnsPagination() {
        saveClaim("CLM-PAGE-001", "claimant-c", ClaimType.MOTOR,
            "SG", ClaimStatus.SUBMITTED, "officer-c");
        saveClaim("CLM-PAGE-002", "claimant-c", ClaimType.MOTOR,
            "SG", ClaimStatus.UNDER_REVIEW, "officer-c");
        saveClaim("CLM-PAGE-003", "claimant-other", ClaimType.PROPERTY,
            "AU", ClaimStatus.APPROVED, "officer-d");

        Page<ClaimResponse> page = claimService.listClaims(
            "claimant-c", null, null, null, null,
            PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt")));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getNumber()).isZero();
    }

    @Test
    void appliesCombinedFilters() {
        saveClaim("CLM-COMB-001", "claimant-d", ClaimType.MOTOR,
            "SG", ClaimStatus.UNDER_REVIEW, "officer-e");
        saveClaim("CLM-COMB-002", "claimant-d", ClaimType.PROPERTY,
            "SG", ClaimStatus.UNDER_REVIEW, "officer-e");
        saveClaim("CLM-COMB-003", "claimant-d", ClaimType.MOTOR,
            "AU", ClaimStatus.UNDER_REVIEW, "officer-e");

        Page<ClaimResponse> page = claimService.listClaims(
            "claimant-d", ClaimStatus.UNDER_REVIEW, "officer-e",
            ClaimType.MOTOR, "SG", PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().getFirst().getClass()).isEqualTo(ClaimResponse.class);
    }

    @Test
    void returnsEmptyPageForNoMatches() {
        saveClaim("CLM-EMPTY-001", "claimant-e", ClaimType.MOTOR,
            "SG", ClaimStatus.SUBMITTED, null);

        Page<ClaimResponse> page = claimService.listClaims(
            "claimant-no-match", null, null, null, null,
            PageRequest.of(0, 20));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    private Claim saveClaim(String claimNumber, String claimantId, ClaimType type,
                            String market, ClaimStatus status, String officerId) {
        Claim claim = new Claim(
            claimNumber, claimantId, type,
            "Integration test claim description",
            LocalDate.now().minusDays(1), market, "SGD",
            new BigDecimal("1000.0000"), new BigDecimal("900.0000")
        );
        claim.changeStatus(status);
        claim.assignOfficer(officerId);
        return claimRepository.saveAndFlush(claim);
    }
}
