package com.insurance.claims.claim.entity;

import java.time.Instant;
import java.util.UUID;

import com.insurance.claims.claim.ClaimStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "claim_status_history")
public class ClaimStatusHistory {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private ClaimStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 30)
    private ClaimStatus newStatus;

    @Column(length = 1000)
    private String reason;

    @Column(name = "actor_id", length = 100)
    private String actorId;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected ClaimStatusHistory() {
    }

    public ClaimStatusHistory(Claim claim, ClaimStatus previousStatus,
                              ClaimStatus newStatus, String reason, String actorId) {
        this.id = UUID.randomUUID();
        this.claim = claim;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.actorId = actorId;
    }

    @PrePersist
    void onCreate() {
        if (changedAt == null) changedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public ClaimStatus getPreviousStatus() { return previousStatus; }
    public ClaimStatus getNewStatus() { return newStatus; }
}
