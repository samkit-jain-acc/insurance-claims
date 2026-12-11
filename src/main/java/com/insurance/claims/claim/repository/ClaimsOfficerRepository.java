package com.insurance.claims.claim.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.claim.entity.ClaimsOfficer;

public interface ClaimsOfficerRepository extends JpaRepository<ClaimsOfficer, UUID> {
    Optional<ClaimsOfficer> findByEmail(String email);
    Optional<ClaimsOfficer> findByOfficerCode(String officerCode);
}