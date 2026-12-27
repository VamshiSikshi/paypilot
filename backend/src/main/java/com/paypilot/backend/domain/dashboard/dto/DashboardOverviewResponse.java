package com.paypilot.backend.domain.dashboard.dto;

import com.paypilot.backend.domain.payment.dto.PaymentListItemResponse;

import java.util.List;

public record DashboardOverviewResponse(
        PaymentSummaryResponse paymentSummary,
        List<PaymentStatusBreakdownResponse> statusBreakdown,
        List<PaymentListItemResponse> recentPayments
) {
}