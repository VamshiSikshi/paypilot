package com.paypilot.backend.domain.dashboard;

import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;

public interface DashboardService {

    DashboardOverviewResponse getOverview(Long merchantId);
}