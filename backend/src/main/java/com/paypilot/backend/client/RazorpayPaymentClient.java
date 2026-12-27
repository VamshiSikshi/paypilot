package com.paypilot.backend.client;

import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Objects;

@Component
public class RazorpayPaymentClient {

    private final RazorpayPaymentFetcher paymentFetcher;

    public RazorpayPaymentClient(RazorpayPaymentFetcher paymentFetcher) {
        this.paymentFetcher = Objects.requireNonNull(paymentFetcher);
    }

    public RazorpayPaymentCollection fetchPayments(
            String accessToken,
            Instant from,
            Instant to,
            int count,
            int skip
    ) {
        return paymentFetcher.fetchPayments(accessToken, from, to, count, skip);
    }
}