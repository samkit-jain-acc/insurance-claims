package com.insurance.claims.workflow.service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.AdditionalInformationNotFoundException;
import com.insurance.claims.claim.AdditionalInformationResponse;
import com.insurance.claims.claim.ClaimConflictException;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.InvalidAdditionalInformationOperationException;
import com.insurance.claims.claim.InvalidClaimTransitionException;
import com.insurance.claims.claim.RequestAdditionalInformation;
import com.insurance.claims.claim.SubmitAdditionalInformation;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.AdditionalInformationRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimStatusHistory;
import com.insurance.claims.claim.repository.AdditionalInformationRequestRepository;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimStatusHistoryRepository;

@Service
public class ClaimWorkflowService {

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED_TRANSITIONS = Map.of(
        ClaimStatus.SUBMITTED, Set.of(ClaimStatus.UNDER_REVIEW),
        ClaimStatus.UNDER_REVIEW, Set.of(
            ClaimStatus.MORE_INFO_REQUIRED, ClaimStatus.APPROVED, ClaimStatus.REJECTED),
        ClaimStatus.MORE_INFO_REQUIRED, Set.of(ClaimStatus.UNDER_REVIEW),
        ClaimStatus.APPROVED, Set.of(ClaimStatus.SETTLED),
        ClaimStatus.REJECTED, Set.of(),
        ClaimStatus.SETTLED, Set.of()
    );

    private final ClaimRepository claimRepository;
    private final ClaimStatusHistoryRepository statusHistoryRepository;
    private final AdditionalInformationRequestRepository additionalInformationRequestRepository;

    public ClaimWorkflowService(ClaimRepository claimRepository,
                                ClaimStatusHistoryRepository statusHistoryRepository,
                                AdditionalInformationRequestRepository additionalInformationRequestRepository) {
        this.claimRepository = claimRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.additionalInformationRequestRepository = additionalInformationRequestRepository;
    }

    @Transactional
    public Claim changeStatus(UUID claimId, UpdateClaimStatusRequest request) {
        Claim claim = findClaim(claimId);
        ClaimStatus previousStatus = claim.getStatus();
        ClaimStatus targetStatus = request.status();

        if (!ALLOWED_TRANSITIONS.getOrDefault(previousStatus, Set.of()).contains(targetStatus)) {
            throw new InvalidClaimTransitionException(claimId, previousStatus, targetStatus);
        }

        if (targetStatus == ClaimStatus.REJECTED
                && (request.reason() == null || request.reason().isBlank())) {
            throw new InvalidClaimTransitionException(claimId, previousStatus, targetStatus);
        }

        String actorId = request.actorId() == null || request.actorId().isBlank()
            ? "SYSTEM" : request.actorId().trim();

        claim.changeStatus(targetStatus);
        statusHistoryRepository.saveAndFlush(new ClaimStatusHistory(
            claim, previousStatus, targetStatus,
            request.reason() == null ? null : request.reason().trim(), actorId));

        try {
            return claimRepository.saveAndFlush(claim);
        } catch (OptimisticLockingFailureException exception) {
            throw new ClaimConflictException(claimId);
        }
    }

    @Transactional
    public AdditionalInformationResponse requestAdditionalInformation(
            UUID claimId, RequestAdditionalInformation request, String actorId) {
        Claim claim = findClaim(claimId);

        if (claim.getStatus() == ClaimStatus.REJECTED || claim.getStatus() == ClaimStatus.SETTLED) {
            throw new InvalidAdditionalInformationOperationException("Terminal claims cannot request additional information");
        }

        if (claim.getStatus() != ClaimStatus.UNDER_REVIEW) {
            throw new InvalidAdditionalInformationOperationException("Claim is not eligible for an additional information request");
        }

        if (request.requestDetails() == null || request.requestDetails().isBlank()) {
            throw new InvalidAdditionalInformationOperationException("Request details must not be blank");
        }

        ClaimStatus previousStatus = claim.getStatus();
        String actor = actorId == null || actorId.isBlank() ? "SYSTEM" : actorId;

        AdditionalInformationRequest informationRequest = new AdditionalInformationRequest(
            claim, request.requestDetails().trim(), request.requestedBy() == null ? actor : request.requestedBy().trim());

        claim.changeStatus(ClaimStatus.MORE_INFO_REQUIRED);
        statusHistoryRepository.saveAndFlush(new ClaimStatusHistory(
            claim, previousStatus, ClaimStatus.MORE_INFO_REQUIRED,
            request.requestDetails().trim(), actor));

        try {
            claimRepository.saveAndFlush(claim);
            AdditionalInformationRequest saved = additionalInformationRequestRepository.saveAndFlush(informationRequest);
            return new AdditionalInformationResponse(
                saved.getId(), claim.getId(), saved.getRequestDetails(), saved.getResponseDetails(),
                saved.getRequestedBy(), saved.getRequestedAt(), saved.getRespondedAt(), claim.getStatus());
        } catch (OptimisticLockingFailureException exception) {
            throw new ClaimConflictException(claimId);
        }
    }

    @Transactional
    public Claim submitAdditionalInformation(
            UUID claimId, SubmitAdditionalInformation request, String claimantId) {
        Claim claim = findClaim(claimId);

        if (claim.getStatus() == ClaimStatus.REJECTED || claim.getStatus() == ClaimStatus.SETTLED) {
            throw new InvalidAdditionalInformationOperationException("Terminal claims cannot accept additional information");
        }

        if (claim.getStatus() != ClaimStatus.MORE_INFO_REQUIRED) {
            throw new InvalidAdditionalInformationOperationException("Claim is not awaiting additional information");
        }

        if (!claim.getClaimantId().equals(claimantId)) {
            throw new InvalidAdditionalInformationOperationException("Only the claimant who owns the claim may submit a response");
        }

        if (request.responseDetails() == null || request.responseDetails().isBlank()) {
            throw new InvalidAdditionalInformationOperationException("Response details must not be blank");
        }

        AdditionalInformationRequest informationRequest = additionalInformationRequestRepository
            .findPendingByClaimId(claimId)
            .orElseThrow(() -> new AdditionalInformationNotFoundException(claimId));

        ClaimStatus previousStatus = claim.getStatus();
        informationRequest.respond(request.responseDetails().trim());
        additionalInformationRequestRepository.saveAndFlush(informationRequest);

        claim.changeStatus(ClaimStatus.UNDER_REVIEW);
        statusHistoryRepository.saveAndFlush(new ClaimStatusHistory(
            claim, previousStatus, ClaimStatus.UNDER_REVIEW,
            "Additional information submitted", claimantId));

        try {
            return claimRepository.saveAndFlush(claim);
        } catch (OptimisticLockingFailureException exception) {
            throw new ClaimConflictException(claimId);
        }
    }

    private Claim findClaim(UUID claimId) {
        return claimRepository.findById(claimId)
            .orElseThrow(() -> new ClaimNotFoundException(claimId));
    }

    public boolean isTransitionAllowed(ClaimStatus from, ClaimStatus to) {
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }
}