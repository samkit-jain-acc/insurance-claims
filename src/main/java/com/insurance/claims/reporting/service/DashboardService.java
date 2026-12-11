package com.insurance.claims.reporting.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.reporting.dto.DashboardSummaryResponse;
import com.insurance.claims.reporting.dto.LiabilityResponse;
import com.insurance.claims.reporting.dto.OfficerWorkloadResponse;
import com.insurance.claims.reporting.repository.DashboardRepository;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        return new DashboardSummaryResponse(
            dashboardRepository.countAllClaims(),
            dashboardRepository.countSubmitted(),
            dashboardRepository.countUnderReview(),
            dashboardRepository.countMoreInfoRequired(),
            dashboardRepository.countApproved(),
            dashboardRepository.countRejected(),
            dashboardRepository.countSettled(),
            dashboardRepository.countOutstanding()
        );
    }

    @Transactional(readOnly = true)
    public List<OfficerWorkloadResponse> workload() {
        return dashboardRepository.workloadRows().stream()
            .map(row -> new OfficerWorkloadResponse(
                String.valueOf(row[0]),
                ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(),
                ((Number) row[3]).longValue()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<LiabilityResponse> liability() {
        return dashboardRepository.liabilityRows().stream()
            .map(row -> new LiabilityResponse(
                String.valueOf(row[0]),
                (BigDecimal) row[1]
            ))
            .toList();
    }
}