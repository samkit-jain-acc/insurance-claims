package com.insurance.claims.claim.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.SubmitClaimRequest;
import com.insurance.claims.claim.entity.Claim;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;

    public ClaimService(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    @Transactional
    public ClaimResponse submit(SubmitClaimRequest request, String claimantId) {
        Claim claim = new Claim(
            UUID.randomUUID().toString(),
            claimantId,
            request.market(),
            request.claimType(),
            request.incidentDate(),
            request.incidentLocation().trim(),
            request.description().trim()
        );

        Claim saved = claimRepository.save(claim);
        return toResponse(saved);
    }

    private ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(
            claim.getReference(),
            claim.getClaimantId(),
            claim.getMarket(),
            claim.getClaimType(),
            claim.getIncidentDate(),
            claim.getIncidentLocation(),
            claim.getDescription(),
            claim.getStatus(),
            claim.getSubmittedAt()
        );
    }
}