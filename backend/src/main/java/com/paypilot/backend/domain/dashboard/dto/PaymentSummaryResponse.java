package com.paypilot.backend.domain.dashboard.dto;

import java.math.BigDecimal;

public record PaymentSummaryResponse(
        long totalPayments,
        long successfulPayments,
        long failedPayments,
        BigDecimal totalPaymentVolume
) {
}