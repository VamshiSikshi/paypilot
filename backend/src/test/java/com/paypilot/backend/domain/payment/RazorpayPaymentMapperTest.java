package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayPaymentMapperTest {

    private RazorpayPaymentMapper mapper;
    private Merchant merchant;

    private static final Instant SYNCED_AT =
            Instant.parse("2026-11-17T12:00:00Z");

    @BeforeEach
    void setUp() {
        mapper = new RazorpayPaymentMapper();

        merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );
    }

    @Test
    void shouldCreateCapturedInrPayment() {
        Payment payment = mapper.create(
                merchant,
                paymentItem("captured", "INR", 150000L, 0L, null),
                SYNCED_AT
        );

        assertEquals("pay_test_123", payment.getRazorpayPaymentId());
        assertEquals(150000L, payment.getAmount());
        assertEquals("INR", payment.getCurrency());
        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
        assertEquals(3540L, payment.getFee());
        assertEquals(540L, payment.getTax());
        assertEquals(0L, payment.getAmountRefunded());
        assertEquals(PaymentRefundStatus.NOT_REFUNDED,
                payment.getRefundStatus());
        assertEquals(merchant, payment.getMerchant());
        assertEquals(SYNCED_AT, payment.getLastSyncedAt());
    }

    @Test
    void shouldMapRefundedPayment() {
        Payment payment = mapper.create(
                merchant,
                paymentItem("refunded", "INR", 150000L, 150000L, "full"),
                SYNCED_AT
        );

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(150000L, payment.getAmountRefunded());
        assertEquals(
                PaymentRefundStatus.FULLY_REFUNDED,
                payment.getRefundStatus()
        );
    }

    @Test
    void shouldDefaultMissingFeeTaxAndRefundedAmountToZero() {
        RazorpayPaymentItem item = paymentItem(
                "authorized", "INR", 150000L, null, null
        );

        item = new RazorpayPaymentItem(
                item.id(),
                item.amount(),
                item.currency(),
                item.status(),
                item.orderId(),
                item.method(),
                item.captured(),
                item.international(),
                item.amountRefunded(),
                item.refundStatus(),
                item.capturedAt(),
                item.description(),
                item.email(),
                item.contact(),
                null,
                null,
                item.errorCode(),
                item.errorDescription(),
                item.errorSource(),
                item.errorReason(),
                item.createdAt(),
                item.notes()
        );

        Payment payment = mapper.create(merchant, item, SYNCED_AT);

        assertEquals(0L, payment.getFee());
        assertEquals(0L, payment.getTax());
        assertEquals(0L, payment.getAmountRefunded());
    }

    @Test
    void shouldRejectNonInrPayment() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.create(
                        merchant,
                        paymentItem("captured", "USD", 150000L, 0L, null),
                        SYNCED_AT
                )
        );
    }

    @Test
    void shouldRejectNonPositiveAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.create(
                        merchant,
                        paymentItem("captured", "INR", 0L, 0L, null),
                        SYNCED_AT
                )
        );
    }

    @Test
    void shouldRejectUnknownPaymentStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.create(
                        merchant,
                        paymentItem("pending", "INR", 150000L, 0L, null),
                        SYNCED_AT
                )
        );
    }

    @Test
    void shouldRejectRefundAmountGreaterThanPaymentAmount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.create(
                        merchant,
                        paymentItem(
                                "refunded", "INR", 150000L, 160000L, "full"
                        ),
                        SYNCED_AT
                )
        );
    }

    @Test
    void shouldPreserveMerchantAndOriginalCreationTimeOnUpdate() {
        Instant originalCreatedAt =
                Instant.parse("2026-10-01T10:00:00Z");

        Payment existing = new Payment(
                merchant,
                "pay_test_123",
                "order_test_123",
                100000L,
                "INR",
                "card",
                originalCreatedAt
        );

        mapper.update(
                existing,
                paymentItem("captured", "INR", 150000L, 0L, null),
                SYNCED_AT
        );

        assertEquals(merchant, existing.getMerchant());
        assertEquals(originalCreatedAt, existing.getCreatedAt());
        assertEquals(150000L, existing.getAmount());
        assertEquals(PaymentStatus.CAPTURED, existing.getStatus());
        assertEquals(SYNCED_AT, existing.getUpdatedAt());
        assertEquals(SYNCED_AT, existing.getLastSyncedAt());
    }

    private RazorpayPaymentItem paymentItem(
            String status,
            String currency,
            Long amount,
            Long amountRefunded,
            String refundStatus
    ) {
        return new RazorpayPaymentItem(
                "pay_test_123",
                amount,
                currency,
                status,
                "order_test_123",
                "card",
                true,
                false,
                amountRefunded,
                refundStatus,
                1790848800L,
                "Test payment",
                "customer@example.com",
                "9999999999",
                3540L,
                540L,
                null,
                null,
                null,
                null,
                1790848800L,
                null
        );
    }
}