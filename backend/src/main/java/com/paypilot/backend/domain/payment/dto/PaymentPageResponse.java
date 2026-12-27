package com.paypilot.backend.domain.payment.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PaymentPageResponse(
        List<PaymentListItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static PaymentPageResponse from(
            Page<PaymentListItemResponse> payments
    ) {
        return new PaymentPageResponse(
                payments.getContent(),
                payments.getNumber(),
                payments.getSize(),
                payments.getTotalElements(),
                payments.getTotalPages(),
                payments.isFirst(),
                payments.isLast()
        );
    }
}