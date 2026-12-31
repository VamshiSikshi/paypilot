package com.paypilot.backend.dto.ai;

import java.math.BigDecimal;

public record AnalyticsSummaryRequest(
        long totalPayments,
        long capturedPayments,
        long failedPayments,
        BigDecimal capturedVolumeInr,
        long completedSyncs,
        long failedSyncs
) {
}
