package com.insurance.claims.claim.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.claims.claim.entity.ClaimStatusHistory;

public interface ClaimStatusHistoryRepository extends JpaRepository<ClaimStatusHistory, UUID> {
}
