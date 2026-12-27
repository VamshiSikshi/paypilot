package com.paypilot.backend.domain.payment;

import java.util.Locale;

public enum PaymentStatus {
    CREATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    REFUNDED;

    public static PaymentStatus fromRazorpay(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException(
                    "Razorpay payment status must not be blank"
            );
        }

        return switch (status.toLowerCase(Locale.ROOT)) {
            case "created" -> CREATED;
            case "authorized" -> AUTHORIZED;
            case "captured" -> CAPTURED;
            case "failed" -> FAILED;
            case "refunded" -> REFUNDED;
            default -> throw new IllegalArgumentException(
                    "Unsupported Razorpay payment status"
            );
        };
    }
}