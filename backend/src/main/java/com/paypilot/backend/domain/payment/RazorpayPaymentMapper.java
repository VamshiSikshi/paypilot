package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Objects;

@Component
public class RazorpayPaymentMapper {

    public Payment create(
            Merchant merchant,
            RazorpayPaymentItem item,
            Instant syncedAt
    ) {
        Objects.requireNonNull(merchant, "Merchant is required");

        validate(item, syncedAt);

        Payment payment = new Payment(
                merchant,
                item.id(),
                item.orderId(),
                item.amount(),
                "INR",
                item.method(),
                Instant.ofEpochSecond(item.createdAt())
        );

        apply(payment, item, syncedAt);

        return payment;
    }

    public void update(
            Payment payment,
            RazorpayPaymentItem item,
            Instant syncedAt
    ) {
        Objects.requireNonNull(payment, "Payment is required");

        validate(item, syncedAt);
        apply(payment, item, syncedAt);
    }

    private void apply(
            Payment payment,
            RazorpayPaymentItem item,
            Instant syncedAt
    ) {
        payment.updateFromRazorpay(
                item.orderId(),
                item.amount(),
                "INR",
                PaymentStatus.fromRazorpay(item.status()),
                item.method(),
                toInstant(item.capturedAt()),
                item.email(),
                item.contact(),
                item.errorCode(),
                item.errorDescription(),
                item.errorSource(),
                item.errorReason(),
                defaultZero(item.fee()),
                defaultZero(item.tax()),
                defaultZero(item.amountRefunded()),
                PaymentRefundStatus.fromRazorpay(item.refundStatus()),
                Boolean.TRUE.equals(item.captured()),
                Boolean.TRUE.equals(item.international()),
                item.description(),
                item.notes() == null ? null : item.notes().toString(),
                syncedAt
        );
    }

    private void validate(
            RazorpayPaymentItem item,
            Instant syncedAt
    ) {
        Objects.requireNonNull(item, "Razorpay payment is required");
        Objects.requireNonNull(syncedAt, "Sync timestamp is required");

        if (!StringUtils.hasText(item.id())) {
            throw new IllegalArgumentException(
                    "Razorpay payment ID is required"
            );
        }

        if (item.amount() == null || item.amount() <= 0) {
            throw new IllegalArgumentException(
                    "Razorpay payment amount must be positive"
            );
        }

        if (!"INR".equalsIgnoreCase(item.currency())) {
            throw new IllegalArgumentException(
                    "Only INR payments are supported"
            );
        }

        if (item.createdAt() == null || item.createdAt() <= 0) {
            throw new IllegalArgumentException(
                    "Valid Razorpay creation timestamp is required"
            );
        }

        validateNonNegative(item.fee(), "fee");
        validateNonNegative(item.tax(), "tax");
        validateNonNegative(item.amountRefunded(), "refunded amount");

        if (item.amountRefunded() != null
                && item.amountRefunded() > item.amount()) {
            throw new IllegalArgumentException(
                    "Refunded amount cannot exceed payment amount"
            );
        }

        // Validate status before modifying the entity.
        PaymentStatus.fromRazorpay(item.status());
        PaymentRefundStatus.fromRazorpay(item.refundStatus());

        if (item.capturedAt() != null && item.capturedAt() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid Razorpay captured timestamp"
            );
        }
    }

    private void validateNonNegative(Long value, String field) {
        if (value != null && value < 0) {
            throw new IllegalArgumentException(
                    "Razorpay " + field + " cannot be negative"
            );
        }
    }

    private Long defaultZero(Long value) {
        return value == null ? 0L : value;
    }

    private Instant toInstant(Long epochSeconds) {
        return epochSeconds == null
                ? null
                : Instant.ofEpochSecond(epochSeconds);
    }
}