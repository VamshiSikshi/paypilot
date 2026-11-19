package com.paypilot.backend.domain.razorpay.dto;

import java.util.List;

public record RazorpayPaymentCollection(
        String entity,
        Integer count,
        List<RazorpayPaymentItem> items
) {
}