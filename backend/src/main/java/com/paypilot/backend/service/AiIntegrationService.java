package com.paypilot.backend.service;

import com.paypilot.backend.client.AiServiceClient;
import com.paypilot.backend.dto.ai.AiHealthResponse;
import com.paypilot.backend.dto.ai.AnalyticsSummaryRequest;
import com.paypilot.backend.dto.ai.AnalyticsSummaryResponse;
import com.paypilot.backend.dto.ai.GeneratedSummaryResponse;
import com.paypilot.backend.domain.dashboard.DashboardService;
import com.paypilot.backend.domain.dashboard.dto.PaymentSummaryResponse;
import com.paypilot.backend.domain.sync.SyncJobRepository;
import com.paypilot.backend.domain.sync.SyncJobStatus;
import org.springframework.stereotype.Service;

@Service
public class AiIntegrationService {

    private final AiServiceClient aiServiceClient;
    private final DashboardService dashboardService;
    private final SyncJobRepository syncJobRepository;

    public AiIntegrationService(AiServiceClient aiServiceClient,
                                DashboardService dashboardService,
                                SyncJobRepository syncJobRepository) {
        this.aiServiceClient = aiServiceClient;
        this.dashboardService = dashboardService;
        this.syncJobRepository = syncJobRepository;
    }

    public AiHealthResponse getAiHealth() {
        return aiServiceClient.getHealth();
    }

    public AnalyticsSummaryResponse getAnalyticsSummary(Long merchantId) {
        PaymentSummaryResponse payments = dashboardService.getOverview(merchantId).paymentSummary();
        AnalyticsSummaryRequest metrics = new AnalyticsSummaryRequest(
                payments.totalPayments(), payments.successfulPayments(),
                payments.failedPayments(), payments.totalPaymentVolume(),
                syncJobRepository.countByMerchantIdAndStatus(merchantId, SyncJobStatus.COMPLETED),
                syncJobRepository.countByMerchantIdAndStatus(merchantId, SyncJobStatus.FAILED));
        try {
            GeneratedSummaryResponse generated = aiServiceClient.generateSummary(metrics);
            if (generated != null && generated.summary() != null
                    && !generated.summary().isBlank() && generated.summary().length() <= 1000) {
                return new AnalyticsSummaryResponse(generated.summary(), "AI_SERVICE", metrics);
            }
        } catch (Exception ignored) {
            // The bounded AI request is optional; never expose its error or request data.
        }
        String fallback = String.format(
                "%d payments: %d captured, %d failed. Captured volume is INR %s. "
                        + "%d syncs completed and %d failed.",
                metrics.totalPayments(), metrics.capturedPayments(), metrics.failedPayments(),
                metrics.capturedVolumeInr().toPlainString(), metrics.completedSyncs(),
                metrics.failedSyncs());
        return new AnalyticsSummaryResponse(fallback, "FALLBACK", metrics);
    }
}
