package com.insurance.claims.claim.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.insurance.claims.claim.entity.AdditionalInformationRequest;

public interface AdditionalInformationRequestRepository
        extends JpaRepository<AdditionalInformationRequest, UUID> {

    @Query("""
        select r from AdditionalInformationRequest r
        where r.claim.id = :claimId and r.responseDetails is null
        order by r.requestedAt desc
        """)
    Optional<AdditionalInformationRequest> findPendingByClaimId(@Param("claimId") UUID claimId);
}