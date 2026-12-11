package com.insurance.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.claims.claim.entity.AdditionalInformationRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.entity.ClaimStatusHistory;
import com.insurance.claims.claim.entity.Claimant;
import com.insurance.claims.claim.entity.ClaimsOfficer;
import com.insurance.claims.claim.repository.AdditionalInformationRequestRepository;
import com.insurance.claims.claim.repository.ClaimRepository;
import com.insurance.claims.claim.repository.ClaimStatusHistoryRepository;
import com.insurance.claims.claim.repository.ClaimantRepository;
import com.insurance.claims.claim.repository.ClaimsOfficerRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ClaimDomainRepositoryTests {

    @Autowired ClaimRepository claimRepository;
    @Autowired ClaimantRepository claimantRepository;
    @Autowired ClaimsOfficerRepository claimsOfficerRepository;
    @Autowired ClaimStatusHistoryRepository statusHistoryRepository;
    @Autowired AdditionalInformationRequestRepository informationRequestRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void persistsAndRetrievesClaimWithUuidEnumAndPrecision() {
        Claim claim = new Claim(
            "CLM-PRECISION-001", "claimant-1", ClaimType.PROPERTY,
            "Roof damage from severe weather", LocalDate.now().minusDays(3),
            "SG", "SGD", new BigDecimal("12500.1234"), new BigDecimal("11800.5000")
        );

        Claim saved = claimRepository.saveAndFlush(claim);
        Claim found = claimRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getId()).isInstanceOf(UUID.class);
        assertThat(found.getClaimType()).isEqualTo(ClaimType.PROPERTY);
        assertThat(found.getStatus()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(found.getClaimedAmount()).isEqualByComparingTo("12500.1234");
        assertThat(found.getEstimatedLiability()).isEqualByComparingTo("11800.5000");
        assertThat(found.getVersion()).isNotNull();
    }

    @Test
    void persistsClaimantAndClaimsOfficer() {
        Claimant claimant = claimantRepository.saveAndFlush(
            new Claimant("Samkit", "Jain", "samkit.claimant@example.com"));
        ClaimsOfficer officer = claimsOfficerRepository.saveAndFlush(
            new ClaimsOfficer("OFFICER-101", "Officer One", "officer.one@example.com", "APAC-MOTOR"));

        assertThat(claimantRepository.findByEmail(claimant.getEmail())).isPresent();
        assertThat(claimsOfficerRepository.findByEmail(officer.getEmail())).isPresent();
    }

    @Test
    void persistsStatusHistoryAndAdditionalInformation() {
        Claim claim = claimRepository.saveAndFlush(new Claim(
            "CLM-HISTORY-001", "claimant-2", ClaimType.MOTOR,
            "Vehicle collision on a major road", LocalDate.now().minusDays(2),
            "AU", "AUD", new BigDecimal("8000.0000"), new BigDecimal("7000.0000")
        ));

        ClaimStatusHistory history = statusHistoryRepository.saveAndFlush(
            new ClaimStatusHistory(claim, ClaimStatus.SUBMITTED,
                ClaimStatus.MORE_INFO_REQUIRED, "Evidence missing", "officer-1"));
        AdditionalInformationRequest request = informationRequestRepository.saveAndFlush(
            new AdditionalInformationRequest(claim, "Provide the incident photograph", "officer-1"));

        assertThat(statusHistoryRepository.findById(history.getId())).isPresent();
        assertThat(informationRequestRepository.findById(request.getId())).isPresent();
    }

    @Test
    void enforcesUniqueClaimNumberAndNegativeAmountConstraint() {
        Claim first = new Claim(
            "CLM-DUPLICATE-001", "claimant-3", ClaimType.MOTOR,
            "Vehicle damage description", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("1000.0000"), new BigDecimal("900.0000")
        );
        claimRepository.saveAndFlush(first);

        Claim duplicate = new Claim(
            "CLM-DUPLICATE-001", "claimant-4", ClaimType.PROPERTY,
            "Property damage description", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("2000.0000"), new BigDecimal("1800.0000")
        );

        assertThatThrownBy(() -> claimRepository.saveAndFlush(duplicate))
            .isInstanceOf(DataIntegrityViolationException.class);

        UUID claimId = UUID.randomUUID();
        assertThatThrownBy(() -> jdbcTemplate.update("""
            insert into claims (id, claim_number, claimant_id, claim_type, description,
                incident_date, market, currency, claimed_amount, estimated_liability,
                status, created_at, updated_at, version)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, claimId, "CLM-NEGATIVE-001", "claimant-5", "MOTOR",
            "Negative amount test description", LocalDate.now(), "SG", "SGD",
            new BigDecimal("-1.0000"), new BigDecimal("100.0000"),
            "SUBMITTED", java.time.Instant.now(), java.time.Instant.now(), 0))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}