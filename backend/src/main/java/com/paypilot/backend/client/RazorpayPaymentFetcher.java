package com.paypilot.backend.client;

import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;

import java.time.Instant;

public interface RazorpayPaymentFetcher {
    RazorpayPaymentCollection fetchPayments(
            String accessToken,
            Instant from,
            Instant to,
            int count,
            int skip
    );
}