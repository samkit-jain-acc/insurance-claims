package com.insurance.claims.claim.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "claims", indexes = {
    @Index(name = "idx_claim_status", columnList = "status"),
    @Index(name = "idx_claim_claimant", columnList = "claimant_id"),
    @Index(name = "idx_claim_market_status", columnList = "market,status"),
    @Index(name = "idx_claim_assigned_officer", columnList = "assigned_officer_id")
})
public class Claim {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 50)
    private String claimNumber;

    @Column(name = "claimant_id", nullable = false, length = 100)
    private String claimantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType claimType;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(nullable = false, length = 20)
    private String market;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "claimed_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal claimedAmount;

    @Column(name = "estimated_liability", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedLiability;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus status;

    @Column(name = "assigned_officer_id", length = 100)
    private String assignedOfficerId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Claim() {
    }

    public Claim(String claimNumber, String claimantId, ClaimType claimType, String description,
                 LocalDate incidentDate, String market, String currency,
                 BigDecimal claimedAmount, BigDecimal estimatedLiability) {
        this.id = UUID.randomUUID();
        this.claimNumber = claimNumber;
        this.claimantId = claimantId;
        this.claimType = claimType;
        this.description = description;
        this.incidentDate = incidentDate;
        this.market = market;
        this.currency = currency;
        this.claimedAmount = claimedAmount;
        this.estimatedLiability = estimatedLiability;
        this.status = ClaimStatus.SUBMITTED;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getClaimNumber() { return claimNumber; }
    public String getClaimantId() { return claimantId; }
    public ClaimType getClaimType() { return claimType; }
    public String getDescription() { return description; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public String getMarket() { return market; }
    public String getCurrency() { return currency; }
    public BigDecimal getClaimedAmount() { return claimedAmount; }
    public BigDecimal getEstimatedLiability() { return estimatedLiability; }
    public ClaimStatus getStatus() { return status; }
    public String getAssignedOfficerId() { return assignedOfficerId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }

    public void assignOfficer(String officerId) { this.assignedOfficerId = officerId; }
    public void changeStatus(ClaimStatus status) { this.status = status; }
}