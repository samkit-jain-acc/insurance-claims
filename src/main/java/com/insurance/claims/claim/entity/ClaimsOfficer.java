package com.insurance.claims.claim.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "claims_officers")
public class ClaimsOfficer {

    @Id
    @Column(columnDefinition = "UUID")
    private UUID id;

    @Column(name = "officer_code", nullable = false, unique = true, length = 100)
    private String officerCode;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, length = 100)
    private String team;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ClaimsOfficer() {
    }

    public ClaimsOfficer(String officerCode, String name, String email, String team) {
        this.id = UUID.randomUUID();
        this.officerCode = officerCode;
        this.name = name;
        this.email = email;
        this.team = team;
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
    public String getOfficerCode() { return officerCode; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getTeam() { return team; }
}