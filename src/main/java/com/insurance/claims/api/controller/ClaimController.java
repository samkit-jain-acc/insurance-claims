package com.insurance.claims.api.controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.claims.claim.AdditionalInformationResponse;
import com.insurance.claims.claim.AssignOfficerRequest;
import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimStatusResponse;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.RequestAdditionalInformation;
import com.insurance.claims.claim.SubmitAdditionalInformation;
import com.insurance.claims.claim.SubmitClaimRequest;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.service.ClaimService;
import com.insurance.claims.workflow.service.ClaimWorkflowService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/claims")
@Validated
@Tag(name = "Claims")
public class ClaimController {

    private final ClaimService claimService;
    private final ClaimWorkflowService claimWorkflowService;

    public ClaimController(ClaimService claimService, ClaimWorkflowService claimWorkflowService) {
        this.claimService = claimService;
        this.claimWorkflowService = claimWorkflowService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLAIMANT')")
    @Operation(summary = "Submit an insurance claim")
    public ResponseEntity<ClaimResponse> submit(@Valid @RequestBody SubmitClaimRequest request,
                                                 Principal principal) {
        ClaimResponse response = claimService.submit(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLAIMANT','CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "Retrieve claim details")
    public ResponseEntity<ClaimResponse> getClaim(@PathVariable UUID id) {
        return ResponseEntity.ok(claimService.getClaim(id));
    }

    @GetMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('CLAIMANT','CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "Track the current claim status")
    public ResponseEntity<ClaimStatusResponse> getClaimStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(claimService.getClaimStatus(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMANT','CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "List claims with optional combined filters and pagination")
    public ResponseEntity<Page<ClaimResponse>> listClaims(
            @Parameter(description = "Claimant identifier") @RequestParam(required = false) String claimantId,
            @Parameter(description = "Claim status") @RequestParam(required = false) ClaimStatus status,
            @Parameter(description = "Assigned officer identifier") @RequestParam(required = false) String assignedOfficerId,
            @Parameter(description = "Claim type") @RequestParam(required = false) ClaimType claimType,
            @Parameter(description = "Market code") @RequestParam(required = false) String market,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(claimService.listClaims(
            claimantId, status, assignedOfficerId, claimType, market, pageable));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "Assign a claims officer to a non-terminal claim")
    public ResponseEntity<ClaimResponse> assignOfficer(@PathVariable UUID id,
                                                        @Valid @RequestBody AssignOfficerRequest request) {
        return ResponseEntity.ok(claimService.assignOfficer(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "Apply an allowed claim lifecycle transition")
    public ResponseEntity<ClaimResponse> changeStatus(@PathVariable UUID id,
                                                       @Valid @RequestBody UpdateClaimStatusRequest request) {
        Claim claim = claimWorkflowService.changeStatus(id, request);
        return ResponseEntity.ok(claimService.toClaimResponse(claim));
    }

    @PostMapping("/{id}/information-requests")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','MANAGER')")
    @Operation(summary = "Request additional information from the claimant")
    public ResponseEntity<AdditionalInformationResponse> requestAdditionalInformation(
            @PathVariable UUID id,
            @Valid @RequestBody RequestAdditionalInformation request,
            Principal principal) {
        AdditionalInformationResponse response = claimWorkflowService.requestAdditionalInformation(
            id, request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/information-responses")
    @PreAuthorize("hasRole('CLAIMANT')")
    @Operation(summary = "Submit a claimant response to an additional information request")
    public ResponseEntity<ClaimResponse> submitAdditionalInformation(
            @PathVariable UUID id,
            @Valid @RequestBody SubmitAdditionalInformation request,
            Principal principal) {
        Claim claim = claimWorkflowService.submitAdditionalInformation(id, request, principal.getName());
        return ResponseEntity.ok(claimService.toClaimResponse(claim));
    }
}