package com.cloudpulse.security;

import com.cloudpulse.auth.AuthService;
import com.cloudpulse.auth.dto.AuthDtos.LoginRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthService authService;

    @Test
    void unauthorizedAndForbiddenEndpointsEnforceRbac() throws Exception {
        // 1. Unauthenticated access must return 401
        mockMvc.perform(get("/api/v1/dashboard/overview"))
                .andExpect(status().isUnauthorized());

        // 2. Viewer cannot access ADMIN user list or connect cloud accounts (403)
        String viewerToken = authService.login(new LoginRequest("viewer@cloudpulse.ai", "CloudPulse#2026")).token();
        mockMvc.perform(get("/api/v1/auth/users")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/cloud/accounts")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountName": "Unauthorized",
                                  "externalAccountId": "111122223333",
                                  "authMode": "DEMO_SIMULATED"
                                }
                                """))
                .andExpect(status().isForbidden());

        // 3. Admin can access user directory and AI Copilot grounded response
        String adminToken = authService.login(new LoginRequest("admin@cloudpulse.ai", "CloudPulse#2026")).token();
        mockMvc.perform(get("/api/v1/auth/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.success").value(true));

        MvcResult aiRes = mockMvc.perform(post("/api/v1/ai/chat")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Why is my AWS CPU utilization increasing?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advisoryOnly").value(true))
                .andReturn();

        JsonNode root = objectMapper.readTree(aiRes.getResponse().getContentAsString());
        assertThat(root.path("data").path("evidenceCitations").size()).isGreaterThan(0);
    }
}
