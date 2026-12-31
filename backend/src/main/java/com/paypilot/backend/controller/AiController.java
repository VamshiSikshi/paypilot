package com.paypilot.backend.controller;

import com.paypilot.backend.dto.ai.AiHealthResponse;
import com.paypilot.backend.dto.ai.AnalyticsSummaryResponse;
import com.paypilot.backend.security.AuthenticatedUserContext;
import com.paypilot.backend.service.AiIntegrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiIntegrationService aiIntegrationService;
    private final AuthenticatedUserContext authenticatedUserContext;

    public AiController(AiIntegrationService aiIntegrationService,
                        AuthenticatedUserContext authenticatedUserContext) {
        this.aiIntegrationService = aiIntegrationService;
        this.authenticatedUserContext = authenticatedUserContext;
    }

    @GetMapping("/health")
    public AiHealthResponse health() {
        return aiIntegrationService.getAiHealth();
    }

    @GetMapping("/analytics/summary")
    public AnalyticsSummaryResponse analyticsSummary() {
        return aiIntegrationService.getAnalyticsSummary(
                authenticatedUserContext.getCurrentUser().merchantId());
    }
}
