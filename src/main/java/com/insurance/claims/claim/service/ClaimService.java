package com.insurance.claims.claim.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.SubmitClaimRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.repository.ClaimRepository;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;

    public ClaimService(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    @Transactional
    public ClaimResponse submit(SubmitClaimRequest request, String claimantId) {
        String claimNumber = "CLM-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Claim claim = new Claim(
            claimNumber,
            claimantId,
            request.claimType(),
            request.description().trim(),
            request.incidentDate(),
            request.market().trim().toUpperCase(),
            request.currency().trim().toUpperCase(),
            request.claimedAmount(),
            request.estimatedLiability()
        );

        Claim saved = claimRepository.save(claim);
        return toResponse(saved);
    }

    private ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(
            claim.getId(),
            claim.getClaimNumber(),
            claim.getClaimantId(),
            claim.getClaimType(),
            claim.getDescription(),
            claim.getIncidentDate(),
            claim.getMarket(),
            claim.getCurrency(),
            claim.getClaimedAmount(),
            claim.getEstimatedLiability(),
            claim.getStatus(),
            claim.getAssignedOfficerId(),
            claim.getCreatedAt(),
            claim.getUpdatedAt(),
            claim.getVersion()
        );
    }
}