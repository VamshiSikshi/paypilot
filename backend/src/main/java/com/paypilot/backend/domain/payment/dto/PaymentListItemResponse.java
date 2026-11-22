package com.paypilot.backend.domain.payment.dto;

import com.paypilot.backend.domain.payment.Payment;
import com.paypilot.backend.domain.payment.PaymentStatus;
import com.paypilot.backend.domain.payment.PaymentRefundStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentListItemResponse(
        Long id,
        String razorpayPaymentId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String method,
        String customerEmail,
        Instant createdAt,
        Instant capturedAt,
        PaymentRefundStatus refundStatus
) {
    public static PaymentListItemResponse from(Payment payment) {
        return new PaymentListItemResponse(
                payment.getId(),
                payment.getRazorpayPaymentId(),
                BigDecimal.valueOf(payment.getAmount(), 2),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getMethod(),
                payment.getCustomerEmail(),
                payment.getCreatedAt(),
                payment.getCapturedAt(),
                payment.getRefundStatus()
        );
    }
}