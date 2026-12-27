package com.paypilot.backend.domain.dashboard.dto;

import com.paypilot.backend.domain.payment.PaymentStatus;

public record PaymentStatusBreakdownResponse(
        PaymentStatus status,
        long count
) {
}