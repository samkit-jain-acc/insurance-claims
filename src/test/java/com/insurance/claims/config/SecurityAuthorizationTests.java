package com.insurance.claims.config;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class SecurityAuthorizationTests {

    @Autowired WebApplicationContext context;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/health"))
            .andExpect(status().isOk());
    }

    @Test
    void dashboardRequiresManagerRole() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "claimant1", roles = "CLAIMANT")
    void claimantCannotAccessDashboard() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "manager1", roles = "MANAGER")
    void managerCanAccessDashboard() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "claimant1", roles = "CLAIMANT")
    void claimantCannotAssignOfficer() throws Exception {
        mockMvc.perform(patch("/api/v1/claims/{id}/assign", UUID.randomUUID())
                .contentType("application/json")
                .content("{\"officerId\":\"OFFICER-101\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "officer1", roles = "CLAIMS_OFFICER")
    void officerCannotAccessManagerDashboard() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/workload"))
            .andExpect(status().isForbidden());
    }
}
