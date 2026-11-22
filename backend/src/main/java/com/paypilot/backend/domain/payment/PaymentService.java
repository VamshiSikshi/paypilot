package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.payment.dto.PaymentPageResponse;
import com.paypilot.backend.domain.payment.dto.PaymentResponse;

import java.time.Instant;

public interface PaymentService {

    PaymentResponse getPayment(Long merchantId, Long paymentId);

    PaymentPageResponse getPayments(
            Long merchantId,
            int page,
            int size,
            PaymentStatus status,
            Instant from,
            Instant to
    );
}