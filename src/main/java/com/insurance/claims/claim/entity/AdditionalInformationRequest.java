package com.insurance.claims.claim.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "additional_information_requests")
public class AdditionalInformationRequest {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Column(name = "request_details", nullable = false, length = 4000)
    private String requestDetails;

    @Column(name = "response_details", length = 4000)
    private String responseDetails;

    @Column(name = "requested_by", nullable = false, length = 100)
    private String requestedBy;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    protected AdditionalInformationRequest() {
    }

    public AdditionalInformationRequest(Claim claim, String requestDetails, String requestedBy) {
        this.id = UUID.randomUUID();
        this.claim = claim;
        this.requestDetails = requestDetails;
        this.requestedBy = requestedBy;
    }

    @PrePersist
    void onCreate() {
        if (requestedAt == null) requestedAt = Instant.now();
    }

    public void respond(String responseDetails) {
        this.responseDetails = responseDetails;
        this.respondedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRequestDetails() { return requestDetails; }
    public String getResponseDetails() { return responseDetails; }
    public Claim getClaim() { return claim; }
    public String getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getRespondedAt() { return respondedAt; }
}