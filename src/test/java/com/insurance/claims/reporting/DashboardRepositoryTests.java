package com.insurance.claims.reporting;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.reporting.dto.DashboardSummaryResponse;
import com.insurance.claims.reporting.dto.LiabilityResponse;
import com.insurance.claims.reporting.dto.OfficerWorkloadResponse;
import com.insurance.claims.reporting.service.DashboardService;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DashboardRepositoryTests {

    @Autowired DashboardService dashboardService;
    @Autowired ClaimRepository claimRepository;

    @Test
    void returnsCorrectStatusCountsAndOutstandingCount() {
        saveClaim("DASH-SUBMITTED", ClaimStatus.SUBMITTED, "OFFICER-101", "SGD", "100.0000");
        saveClaim("DASH-UNDER", ClaimStatus.UNDER_REVIEW, "OFFICER-101", "SGD", "200.0000");
        saveClaim("DASH-MORE", ClaimStatus.MORE_INFO_REQUIRED, "OFFICER-102", "AUD", "300.0000");
        saveClaim("DASH-APPROVED", ClaimStatus.APPROVED, "OFFICER-102", "AUD", "400.0000");
        saveClaim("DASH-REJECTED", ClaimStatus.REJECTED, null, "SGD", "500.0000");
        saveClaim("DASH-SETTLED", ClaimStatus.SETTLED, null, "SGD", "600.0000");

        DashboardSummaryResponse summary = dashboardService.summary();

        assertThat(summary.totalClaims()).isEqualTo(6);
        assertThat(summary.submittedClaims()).isEqualTo(1);
        assertThat(summary.underReviewClaims()).isEqualTo(1);
        assertThat(summary.informationRequiredClaims()).isEqualTo(1);
        assertThat(summary.approvedClaims()).isEqualTo(1);
        assertThat(summary.rejectedClaims()).isEqualTo(1);
        assertThat(summary.settledClaims()).isEqualTo(1);
        assertThat(summary.outstandingClaims()).isEqualTo(4);
    }

    @Test
    void returnsZerosForEmptyDatabase() {
        DashboardSummaryResponse summary = dashboardService.summary();

        assertThat(summary.totalClaims()).isZero();
        assertThat(summary.outstandingClaims()).isZero();
        assertThat(dashboardService.workload()).isEmpty();
        assertThat(dashboardService.liability()).isEmpty();
    }

    @Test
    void groupsWorkloadByOfficer() {
        saveClaim("WORK-1", ClaimStatus.SUBMITTED, "OFFICER-101", "SGD", "100.0000");
        saveClaim("WORK-2", ClaimStatus.APPROVED, "OFFICER-101", "SGD", "200.0000");
        saveClaim("WORK-3", ClaimStatus.SETTLED, "OFFICER-101", "SGD", "300.0000");
        saveClaim("WORK-4", ClaimStatus.UNDER_REVIEW, null, "AUD", "400.0000");

        java.util.List<OfficerWorkloadResponse> workload = dashboardService.workload();

        OfficerWorkloadResponse officer101 = workload.stream()
            .filter(item -> item.officerId().equals("OFFICER-101"))
            .findFirst().orElseThrow();
        OfficerWorkloadResponse unassigned = workload.stream()
            .filter(item -> item.officerId().equals("UNASSIGNED"))
            .findFirst().orElseThrow();

        assertThat(officer101.assignedClaims()).isEqualTo(3);
        assertThat(officer101.outstandingClaims()).isEqualTo(2);
        assertThat(officer101.settledClaims()).isEqualTo(1);
        assertThat(unassigned.assignedClaims()).isEqualTo(1);
    }

    @Test
    void calculatesLiabilityByCurrencyAndExcludesRejectedAndSettled() {
        saveClaim("LIAB-SGD-1", ClaimStatus.SUBMITTED, "OFFICER-101", "SGD", "100.1234");
        saveClaim("LIAB-SGD-2", ClaimStatus.APPROVED, "OFFICER-101", "SGD", "200.8766");
        saveClaim("LIAB-AUD-1", ClaimStatus.MORE_INFO_REQUIRED, "OFFICER-102", "AUD", "300.5000");
        saveClaim("LIAB-REJECTED", ClaimStatus.REJECTED, null, "SGD", "900.0000");
        saveClaim("LIAB-SETTLED", ClaimStatus.SETTLED, null, "AUD", "800.0000");

        java.util.List<LiabilityResponse> liabilities = dashboardService.liability();

        LiabilityResponse sgd = liabilities.stream().filter(item -> item.currency().equals("SGD"))
            .findFirst().orElseThrow();
        LiabilityResponse aud = liabilities.stream().filter(item -> item.currency().equals("AUD"))
            .findFirst().orElseThrow();

        assertThat(sgd.estimatedLiability()).isEqualByComparingTo("301.0000");
        assertThat(aud.estimatedLiability()).isEqualByComparingTo("300.5000");
        assertThat(liabilities).noneMatch(item -> item.currency().equals("SGD")
            && item.estimatedLiability().compareTo(new BigDecimal("900.0000")) >= 0);
    }

    private void saveClaim(String number, ClaimStatus status, String officerId,
                           String currency, String liability) {
        Claim claim = new Claim(number, "claimant-1", ClaimType.MOTOR,
            "Dashboard integration test description", LocalDate.now().minusDays(1),
            "SG", currency, new BigDecimal("100.0000"), new BigDecimal(liability));
        claim.changeStatus(status);
        claim.assignOfficer(officerId);
        claimRepository.saveAndFlush(claim);
    }
}
