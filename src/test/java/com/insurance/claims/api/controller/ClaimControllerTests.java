package com.insurance.claims.api.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.insurance.claims.claim.AdditionalInformationResponse;
import com.insurance.claims.claim.AssignOfficerRequest;
import com.insurance.claims.claim.ClaimNotFoundException;
import com.insurance.claims.claim.ClaimResponse;
import com.insurance.claims.claim.ClaimStatus;
import com.insurance.claims.claim.ClaimStatusResponse;
import com.insurance.claims.claim.ClaimType;
import com.insurance.claims.claim.RequestAdditionalInformation;
import com.insurance.claims.claim.SubmitAdditionalInformation;
import com.insurance.claims.claim.UpdateClaimStatusRequest;
import com.insurance.claims.claim.entity.Claim;
import com.insurance.claims.claim.service.ClaimService;
import com.insurance.claims.config.ApiExceptionHandler;
import com.insurance.claims.workflow.service.ClaimWorkflowService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClaimControllerTests {

    @Mock ClaimService claimService;
    @Mock ClaimWorkflowService claimWorkflowService;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClaimController(claimService, claimWorkflowService))
            .setControllerAdvice(new ApiExceptionHandler())
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();
    }

    @Test
    void retrievesExistingClaim() throws Exception {
        UUID id = UUID.randomUUID();
        when(claimService.getClaim(id)).thenReturn(claimResponse(id));

        mockMvc.perform(get("/api/v1/claims/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.claimNumber").value("CLM-TEST-001"))
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    void returns404ForMissingClaim() throws Exception {
        UUID id = UUID.randomUUID();
        when(claimService.getClaim(id)).thenThrow(new ClaimNotFoundException(id));

        mockMvc.perform(get("/api/v1/claims/{id}", id))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("CLAIM_NOT_FOUND"));
    }

    @Test
    void tracksClaimStatus() throws Exception {
        UUID id = UUID.randomUUID();
        when(claimService.getClaimStatus(id)).thenReturn(
            new ClaimStatusResponse(id, "CLM-TEST-001", ClaimStatus.UNDER_REVIEW, Instant.now(), 1L));

        mockMvc.perform(get("/api/v1/claims/{id}/status", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    void filtersAndPaginatesClaimList() throws Exception {
        ClaimResponse claim = claimResponse(UUID.randomUUID());
        when(claimService.listClaims(eq("claimant-1"), eq(ClaimStatus.UNDER_REVIEW),
            eq("officer-1"), eq(ClaimType.MOTOR), eq("SG"), any()))
            .thenReturn(new PageImpl<>(List.of(claim), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/v1/claims")
                .param("claimantId", "claimant-1")
                .param("status", "UNDER_REVIEW")
                .param("assignedOfficerId", "officer-1")
                .param("claimType", "MOTOR")
                .param("market", "SG")
                .param("page", "0")
                .param("size", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].claimNumber").value("CLM-TEST-001"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void returnsEmptyClaimList() throws Exception {
        when(claimService.listClaims(eq("missing"), eq(null), eq(null), eq(null), eq(null), any()))
            .thenReturn(Page.empty(PageRequest.of(0, 20)));

        mockMvc.perform(get("/api/v1/claims").param("claimantId", "missing"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty())
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void assignsOfficerThroughPatchEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        when(claimService.assignOfficer(eq(id), any(AssignOfficerRequest.class)))
            .thenReturn(claimResponse(id));

        mockMvc.perform(patch("/api/v1/claims/{id}/assign", id)
                .principal(() -> "officer1")
                .contentType("application/json")
                .content("{\"officerId\":\"OFFICER-101\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.assignedOfficerId").value("officer-1"));
    }

    @Test
    void changesClaimStatusThroughPatchEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        Claim claim = new Claim("CLM-STATUS-001", "claimant-1", ClaimType.MOTOR,
            "Status test description", LocalDate.now().minusDays(1), "SG", "SGD",
            new BigDecimal("1000.0000"), new BigDecimal("900.0000"));
        claim.changeStatus(ClaimStatus.UNDER_REVIEW);
        when(claimWorkflowService.changeStatus(eq(id), any(UpdateClaimStatusRequest.class))).thenReturn(claim);
        when(claimService.toClaimResponse(claim)).thenReturn(claimResponse(id));

        mockMvc.perform(patch("/api/v1/claims/{id}/status", id)
                .principal(() -> "officer1")
                .contentType("application/json")
                .content("{\"status\":\"UNDER_REVIEW\",\"actorId\":\"officer1\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void requestsAdditionalInformationThroughPostEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        AdditionalInformationResponse response = new AdditionalInformationResponse(
            UUID.randomUUID(), id, "Provide police report", null, "officer1",
            Instant.now(), null, ClaimStatus.MORE_INFO_REQUIRED);
        when(claimWorkflowService.requestAdditionalInformation(eq(id),
            any(RequestAdditionalInformation.class), eq("officer1"))).thenReturn(response);

        mockMvc.perform(post("/api/v1/claims/{id}/information-requests", id)
                .principal(() -> "officer1")
                .contentType("application/json")
                .content("{\"requestDetails\":\"Please provide the police report\",\"requestedBy\":\"officer1\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.requestDetails").value("Provide police report"));
    }

    @Test
    void submitsAdditionalInformationThroughPostEndpoint() throws Exception {
        UUID id = UUID.randomUUID();
        Claim claim = new Claim("CLM-RESPONSE-001", "claimant1", ClaimType.MOTOR,
            "Response test description", LocalDate.now().minusDays(1), "SG", "SGD",
            new BigDecimal("1000.0000"), new BigDecimal("900.0000"));
        claim.changeStatus(ClaimStatus.UNDER_REVIEW);
        when(claimWorkflowService.submitAdditionalInformation(eq(id),
            any(SubmitAdditionalInformation.class), eq("claimant1"))).thenReturn(claim);
        when(claimService.toClaimResponse(claim)).thenReturn(claimResponse(id));

        mockMvc.perform(post("/api/v1/claims/{id}/information-responses", id)
                .principal(() -> "claimant1")
                .contentType("application/json")
                .content("{\"responseDetails\":\"The requested police report is attached\"}"))
            .andExpect(status().isOk());
    }

    private ClaimResponse claimResponse(UUID id) {
        return new ClaimResponse(
            id, "CLM-TEST-001", "claimant-1", ClaimType.MOTOR,
            "Vehicle collision description", LocalDate.now().minusDays(1),
            "SG", "SGD", new BigDecimal("1000.0000"),
            new BigDecimal("900.0000"), ClaimStatus.UNDER_REVIEW,
            "officer-1", Instant.now(), Instant.now(), 1L
        );
    }
}