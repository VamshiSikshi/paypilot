package com.paypilot.backend.domain.razorpay.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

public record RazorpayPaymentItem(
        String id,
        Long amount,
        String currency,
        String status,

        @JsonProperty("order_id")
        String orderId,

        String method,
        Boolean captured,
        Boolean international,

        @JsonProperty("amount_refunded")
        Long amountRefunded,

        @JsonProperty("refund_status")
        String refundStatus,

        @JsonProperty("captured_at")
        Long capturedAt,

        String description,
        String email,
        String contact,
        Long fee,
        Long tax,

        @JsonProperty("error_code")
        String errorCode,

        @JsonProperty("error_description")
        String errorDescription,

        @JsonProperty("error_source")
        String errorSource,

        @JsonProperty("error_reason")
        String errorReason,

        @JsonProperty("created_at")
        Long createdAt,

        JsonNode notes
) {
}