package com.insurance.claims.claim.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.claim.entity.Claim;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    Optional<Claim> findByReference(String reference);
}
