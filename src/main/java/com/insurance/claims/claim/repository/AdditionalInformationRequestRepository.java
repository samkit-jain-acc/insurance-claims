package com.insurance.claims.claim.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.claim.entity.AdditionalInformationRequest;

public interface AdditionalInformationRequestRepository
        extends JpaRepository<AdditionalInformationRequest, UUID> {
}
