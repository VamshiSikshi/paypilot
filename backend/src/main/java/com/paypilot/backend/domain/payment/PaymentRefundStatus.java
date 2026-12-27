package com.paypilot.backend.domain.payment;

import java.util.Locale;

public enum PaymentRefundStatus {
    NOT_REFUNDED,
    PARTIALLY_REFUNDED,
    FULLY_REFUNDED;

    public static PaymentRefundStatus fromRazorpay(String status) {
        if (status == null || status.isBlank()) {
            return NOT_REFUNDED;
        }

        return switch (status.toLowerCase(Locale.ROOT)) {
            case "partial" -> PARTIALLY_REFUNDED;
            case "full" -> FULLY_REFUNDED;
            default -> throw new IllegalArgumentException(
                    "Unsupported Razorpay refund status"
            );
        };
    }
}