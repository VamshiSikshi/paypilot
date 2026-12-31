package com.paypilot.backend.controller;

import com.paypilot.backend.dto.ai.AiHealthResponse;
import com.paypilot.backend.dto.ai.AnalyticsSummaryRequest;
import com.paypilot.backend.dto.ai.AnalyticsSummaryResponse;
import com.paypilot.backend.security.AuthenticatedUser;
import com.paypilot.backend.security.AuthenticatedUserContext;
import com.paypilot.backend.domain.user.UserRole;
import java.math.BigDecimal;
import com.paypilot.backend.exception.AiServiceUnavailableException;
import com.paypilot.backend.service.AiIntegrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.paypilot.backend.security.JwtAuthenticationFilter;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@WebMvcTest(AiController.class)
@AutoConfigureMockMvc(addFilters = false)
class AiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiIntegrationService aiIntegrationService;

    @MockitoBean
    private AuthenticatedUserContext authenticatedUserContext;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldReturnAiHealth() throws Exception {

        given(aiIntegrationService.getAiHealth())
                .willReturn(new AiHealthResponse(
                        "paypilot-ai",
                        "UP",
                        "v1"
                ));

        mockMvc.perform(get("/api/v1/ai/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("paypilot-ai"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.version").value("v1"));
    }

    @Test
    void shouldReturn503WhenAiServiceUnavailable() throws Exception {

        given(aiIntegrationService.getAiHealth())
                .willThrow(new AiServiceUnavailableException(
                        new RuntimeException("Connection refused")
                ));

        mockMvc.perform(get("/api/v1/ai/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("AI_SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message")
                        .value("AI service is currently unavailable"));
    }

    @Test
    void shouldReturnMerchantScopedAnalyticsSummary() throws Exception {
        given(authenticatedUserContext.getCurrentUser())
                .willReturn(new AuthenticatedUser(5L, 10L, UserRole.OWNER));
        given(aiIntegrationService.getAnalyticsSummary(10L))
                .willReturn(new AnalyticsSummaryResponse(
                        "10 payments were synchronized.", "AI_SERVICE",
                        new AnalyticsSummaryRequest(10, 7, 2,
                                new BigDecimal("15000.00"), 3, 1)));

        mockMvc.perform(get("/api/v1/ai/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("10 payments were synchronized."))
                .andExpect(jsonPath("$.source").value("AI_SERVICE"))
                .andExpect(jsonPath("$.metrics.completedSyncs").value(3));
    }
}
