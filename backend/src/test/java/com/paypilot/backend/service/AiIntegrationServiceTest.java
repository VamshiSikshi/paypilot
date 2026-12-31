package com.paypilot.backend.service;

import com.paypilot.backend.client.AiServiceClient;
import com.paypilot.backend.domain.dashboard.DashboardService;
import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.domain.dashboard.dto.PaymentSummaryResponse;
import com.paypilot.backend.domain.sync.SyncJobRepository;
import com.paypilot.backend.domain.sync.SyncJobStatus;
import com.paypilot.backend.dto.ai.AnalyticsSummaryRequest;
import com.paypilot.backend.dto.ai.AnalyticsSummaryResponse;
import com.paypilot.backend.dto.ai.GeneratedSummaryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AiIntegrationServiceTest {
    @Mock private AiServiceClient aiServiceClient;
    @Mock private DashboardService dashboardService;
    @Mock private SyncJobRepository syncJobRepository;
    @InjectMocks private AiIntegrationService service;

    private void givenAggregates() {
        given(dashboardService.getOverview(10L)).willReturn(new DashboardOverviewResponse(
                new PaymentSummaryResponse(10, 7, 2, new BigDecimal("15000.00")),
                List.of(), List.of()));
        given(syncJobRepository.countByMerchantIdAndStatus(10L, SyncJobStatus.COMPLETED))
                .willReturn(3L);
        given(syncJobRepository.countByMerchantIdAndStatus(10L, SyncJobStatus.FAILED))
                .willReturn(1L);
    }

    @Test
    void sendsOnlyAggregatedMerchantMetrics() {
        givenAggregates();
        given(aiServiceClient.generateSummary(any())).willReturn(
                new GeneratedSummaryResponse("Seven payments were captured."));

        AnalyticsSummaryResponse response = service.getAnalyticsSummary(10L);

        ArgumentCaptor<AnalyticsSummaryRequest> request =
                ArgumentCaptor.forClass(AnalyticsSummaryRequest.class);
        then(aiServiceClient).should().generateSummary(request.capture());
        assertThat(request.getValue()).isEqualTo(new AnalyticsSummaryRequest(
                10, 7, 2, new BigDecimal("15000.00"), 3, 1));
        assertThat(response.source()).isEqualTo("AI_SERVICE");
        assertThat(response.summary()).isEqualTo("Seven payments were captured.");
    }

    @Test
    void fallsBackToAggregatesWhenAiRequestFails() {
        givenAggregates();
        given(aiServiceClient.generateSummary(any()))
                .willThrow(new RuntimeException("private upstream detail"));

        AnalyticsSummaryResponse response = service.getAnalyticsSummary(10L);

        assertThat(response.source()).isEqualTo("FALLBACK");
        assertThat(response.summary()).contains("10 payments", "7 captured", "2 failed",
                "15000.00", "3 syncs completed", "1 failed");
        assertThat(response.summary()).doesNotContain("private upstream detail");
    }

    @Test
    void fallsBackWhenAiReturnsEmptySummary() {
        givenAggregates();
        given(aiServiceClient.generateSummary(any()))
                .willReturn(new GeneratedSummaryResponse(" "));

        assertThat(service.getAnalyticsSummary(10L).source()).isEqualTo("FALLBACK");
    }
}
