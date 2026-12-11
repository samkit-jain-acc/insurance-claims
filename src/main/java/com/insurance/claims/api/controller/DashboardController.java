package com.insurance.claims.api.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.claims.reporting.dto.DashboardSummaryResponse;
import com.insurance.claims.reporting.dto.LiabilityResponse;
import com.insurance.claims.reporting.dto.OfficerWorkloadResponse;
import com.insurance.claims.reporting.service.DashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Get claim status and outstanding claim counts")
    public ResponseEntity<DashboardSummaryResponse> summary() {
        return ResponseEntity.ok(dashboardService.summary());
    }

    @GetMapping("/workload")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Get claims grouped by assigned officer")
    public ResponseEntity<List<OfficerWorkloadResponse>> workload() {
        return ResponseEntity.ok(dashboardService.workload());
    }

    @GetMapping("/liability")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Get outstanding estimated liability grouped by currency")
    public ResponseEntity<List<LiabilityResponse>> liability() {
        return ResponseEntity.ok(dashboardService.liability());
    }
}
