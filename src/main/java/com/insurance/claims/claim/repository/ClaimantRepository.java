package com.insurance.claims.claim.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.claim.entity.Claimant;

public interface ClaimantRepository extends JpaRepository<Claimant, UUID> {
    Optional<Claimant> findByEmail(String email);
}
