package com.insurance.claims.api.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.SubmitClaimRequest;
import com.insurance.claims.claim.service.ClaimService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/claims")
@Validated
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLAIMANT')")
    public ResponseEntity<ClaimResponse> submit(@Valid @RequestBody SubmitClaimRequest request,
                                                 Principal principal) {
        ClaimResponse response = claimService.submit(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
