package com.insurance.claims.claim.service;

import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.AssignOfficerRequest;
import com.insurance.claims.claim.ClaimConflictException;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimStatusResponse;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.InvalidOfficerException;
import com.insurance.claims.claim.SubmitClaimRequest;
import com.insurance.claims.claim.TerminalClaimException;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimsOfficer;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimsOfficerRepository;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ClaimsOfficerRepository claimsOfficerRepository;

    public ClaimService(ClaimRepository claimRepository,
                        ClaimsOfficerRepository claimsOfficerRepository) {
        this.claimRepository = claimRepository;
        this.claimsOfficerRepository = claimsOfficerRepository;
    }

    @Transactional
    public ClaimResponse submit(SubmitClaimRequest request, String claimantId) {
        String claimNumber = "CLM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Claim claim = new Claim(
            claimNumber, claimantId, request.claimType(), request.description().trim(),
            request.incidentDate(), request.market().trim().toUpperCase(),
            request.currency().trim().toUpperCase(), request.claimedAmount(),
            request.estimatedLiability()
        );
        return toResponse(claimRepository.save(claim));
    }

    @Transactional(readOnly = true)
    public ClaimResponse getClaim(UUID claimId) {
        return toResponse(findClaim(claimId));
    }

    @Transactional(readOnly = true)
    public ClaimStatusResponse getClaimStatus(UUID claimId) {
        Claim claim = findClaim(claimId);
        return new ClaimStatusResponse(claim.getId(), claim.getClaimNumber(), claim.getStatus(),
            claim.getUpdatedAt(), claim.getVersion());
    }

    @Transactional(readOnly = true)
    public Page<ClaimResponse> listClaims(String claimantId, ClaimStatus status,
                                          String assignedOfficerId, ClaimType claimType,
                                          String market, Pageable pageable) {
        Specification<Claim> specification = Specification.allOf(
            hasClaimant(claimantId), hasStatus(status), hasAssignedOfficer(assignedOfficerId),
            hasClaimType(claimType), hasMarket(market));
        return claimRepository.findAll(specification, pageable).map(this::toResponse);
    }

    @Transactional
    public ClaimResponse assignOfficer(UUID claimId, AssignOfficerRequest request) {
        Claim claim = findClaim(claimId);

        if (claim.getStatus() == ClaimStatus.REJECTED || claim.getStatus() == ClaimStatus.SETTLED) {
            throw new TerminalClaimException(claimId, claim.getStatus());
        }

        ClaimsOfficer officer = claimsOfficerRepository
            .findByOfficerCode(request.officerId().trim())
            .orElseThrow(() -> new InvalidOfficerException(request.officerId()));

        claim.assignOfficer(officer.getOfficerCode());

        try {
            Claim saved = claimRepository.saveAndFlush(claim);
            return toResponse(saved);
        } catch (OptimisticLockingFailureException exception) {
            throw new ClaimConflictException(claimId);
        }
    }

    private Claim findClaim(UUID claimId) {
        return claimRepository.findById(claimId)
            .orElseThrow(() -> new ClaimNotFoundException(claimId));
    }

    private Specification<Claim> hasClaimant(String claimantId) {
        return (root, query, criteriaBuilder) -> claimantId == null || claimantId.isBlank()
            ? criteriaBuilder.conjunction()
            : criteriaBuilder.equal(root.get("claimantId"), claimantId);
    }

    private Specification<Claim> hasStatus(ClaimStatus status) {
        return (root, query, criteriaBuilder) -> status == null
            ? criteriaBuilder.conjunction()
            : criteriaBuilder.equal(root.get("status"), status);
    }

    private Specification<Claim> hasAssignedOfficer(String assignedOfficerId) {
        return (root, query, criteriaBuilder) -> assignedOfficerId == null || assignedOfficerId.isBlank()
            ? criteriaBuilder.conjunction()
            : criteriaBuilder.equal(root.get("assignedOfficerId"), assignedOfficerId);
    }

    private Specification<Claim> hasClaimType(ClaimType claimType) {
        return (root, query, criteriaBuilder) -> claimType == null
            ? criteriaBuilder.conjunction()
            : criteriaBuilder.equal(root.get("claimType"), claimType);
    }

    private Specification<Claim> hasMarket(String market) {
        return (root, query, criteriaBuilder) -> market == null || market.isBlank()
            ? criteriaBuilder.conjunction()
            : criteriaBuilder.equal(criteriaBuilder.upper(root.get("market")), market.trim().toUpperCase());
    }

    private ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(
            claim.getId(), claim.getClaimNumber(), claim.getClaimantId(), claim.getClaimType(),
            claim.getDescription(), claim.getIncidentDate(), claim.getMarket(), claim.getCurrency(),
            claim.getClaimedAmount(), claim.getEstimatedLiability(), claim.getStatus(),
            claim.getAssignedOfficerId(), claim.getCreatedAt(), claim.getUpdatedAt(), claim.getVersion()
        );
    }

    public ClaimResponse toClaimResponse(Claim claim) {
        return toResponse(claim);
    }
}