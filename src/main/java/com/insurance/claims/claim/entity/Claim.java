package com.insurance.claims.claim.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.insurance.claims.claim.ClaimMarket;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 36)
    private String reference;

    @Column(name = "claimant_id", nullable = false, length = 100)
    private String claimantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimMarket market;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType claimType;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "incident_location", nullable = false, length = 200)
    private String incidentLocation;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ClaimStatus status;

    @Column(name = "submitted_at", nullable = false)
    private OffsetDateTime submittedAt;

    protected Claim() {
    }

    public Claim(String reference, String claimantId, ClaimMarket market, ClaimType claimType,
                 LocalDate incidentDate, String incidentLocation, String description) {
        this.reference = reference;
        this.claimantId = claimantId;
        this.market = market;
        this.claimType = claimType;
        this.incidentDate = incidentDate;
        this.incidentLocation = incidentLocation;
        this.description = description;
        this.status = ClaimStatus.SUBMITTED;
        this.submittedAt = OffsetDateTime.now();
    }

    public String getReference() { return reference; }
    public String getClaimantId() { return claimantId; }
    public ClaimMarket getMarket() { return market; }
    public ClaimType getClaimType() { return claimType; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public String getIncidentLocation() { return incidentLocation; }
    public String getDescription() { return description; }
    public ClaimStatus getStatus() { return status; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
}
