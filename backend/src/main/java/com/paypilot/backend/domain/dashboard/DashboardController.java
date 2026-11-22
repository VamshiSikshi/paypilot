package com.paypilot.backend.controller;

import com.paypilot.backend.domain.dashboard.DashboardService;
import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.security.AuthenticatedUser;
import com.paypilot.backend.security.AuthenticatedUserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AuthenticatedUserContext authenticatedUserContext;

    public DashboardController(
            DashboardService dashboardService,
            AuthenticatedUserContext authenticatedUserContext
    ) {
        this.dashboardService = dashboardService;
        this.authenticatedUserContext = authenticatedUserContext;
    }

    @GetMapping("/overview")
    public DashboardOverviewResponse getOverview() {

        AuthenticatedUser user =
                authenticatedUserContext.getCurrentUser();

        return dashboardService.getOverview(user.merchantId());
    }
}