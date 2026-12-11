package com.insurance.claims.reporting.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.insurance.claims.claim.entity.Claim;

public interface DashboardRepository extends JpaRepository<Claim, java.util.UUID> {

    @Query("select count(c) from Claim c")
    long countAllClaims();

    @Query("select count(c) from Claim c where c.status = 'SUBMITTED'")
    long countSubmitted();

    @Query("select count(c) from Claim c where c.status = 'UNDER_REVIEW'")
    long countUnderReview();

    @Query("select count(c) from Claim c where c.status = 'MORE_INFO_REQUIRED'")
    long countMoreInfoRequired();

    @Query("select count(c) from Claim c where c.status = 'APPROVED'")
    long countApproved();

    @Query("select count(c) from Claim c where c.status = 'REJECTED'")
    long countRejected();

    @Query("select count(c) from Claim c where c.status = 'SETTLED'")
    long countSettled();

    @Query("select count(c) from Claim c where c.status in ('SUBMITTED','UNDER_REVIEW','MORE_INFO_REQUIRED','APPROVED')")
    long countOutstanding();

    @Query(value = """
        select coalesce(assigned_officer_id, 'UNASSIGNED') as officer_id,
               count(*) as assigned_claims,
               sum(case when status in ('SUBMITTED','UNDER_REVIEW','MORE_INFO_REQUIRED','APPROVED') then 1 else 0 end) as outstanding_claims,
               sum(case when status = 'SETTLED' then 1 else 0 end) as settled_claims
        from claims
        group by assigned_officer_id
        order by officer_id
        """, nativeQuery = true)
    List<Object[]> workloadRows();

    @Query(value = """
        select currency, coalesce(sum(estimated_liability), 0)
        from claims
        where status in ('SUBMITTED','UNDER_REVIEW','MORE_INFO_REQUIRED','APPROVED')
        group by currency
        order by currency
        """, nativeQuery = true)
    List<Object[]> liabilityRows();
}