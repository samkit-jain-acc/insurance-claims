package com.insurance.claims.workflow.service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.ClaimConflictException;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.InvalidClaimTransitionException;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimStatusHistory;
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

    public ClaimWorkflowService(ClaimRepository claimRepository,
                                ClaimStatusHistoryRepository statusHistoryRepository) {
        this.claimRepository = claimRepository;
        this.statusHistoryRepository = statusHistoryRepository;
    }

    @Transactional
    public Claim changeStatus(UUID claimId, UpdateClaimStatusRequest request) {
        Claim claim = claimRepository.findById(claimId)
            .orElseThrow(() -> new ClaimNotFoundException(claimId));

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

    public boolean isTransitionAllowed(ClaimStatus from, ClaimStatus to) {
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }
}
