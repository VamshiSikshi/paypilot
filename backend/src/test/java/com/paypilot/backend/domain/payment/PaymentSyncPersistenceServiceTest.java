package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.flyway.enabled=false")
@Import({
        PaymentSyncPersistenceService.class,
        RazorpayPaymentMapper.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentSyncPersistenceServiceTest {

    @Autowired
    private PaymentSyncPersistenceService persistenceService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    private Merchant merchant;

    private final Instant syncedAt =
            Instant.parse("2026-11-17T12:00:00Z");

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        merchantRepository.deleteAll();

        merchant = merchantRepository.saveAndFlush(
                new Merchant(
                        "acc_test_123",
                        "Test Business",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );
    }

    @Test
    void persistPage_shouldCreateNewPayment() {
        RazorpayPaymentItem item = paymentItem(
                "pay_test_001",
                150000L,
                "created"
        );

        PaymentSyncPersistenceService.PageResult result =
                persistenceService.persistPage(
                        merchant.getId(),
                        List.of(item),
                        syncedAt
                );

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.updated()).isZero();

        Payment saved = paymentRepository
                .findByRazorpayPaymentId("pay_test_001")
                .orElseThrow();

        assertThat(saved.getMerchant().getId())
                .isEqualTo(merchant.getId());
        assertThat(saved.getAmount()).isEqualTo(150000L);
        assertThat(saved.getCurrency()).isEqualTo("INR");
        assertThat(saved.getStatus()).isEqualTo(PaymentStatus.CREATED);
        assertThat(saved.getLastSyncedAt()).isEqualTo(syncedAt);
    }

    @Test
    void persistPage_shouldUpdateExistingPaymentWithoutCreatingDuplicate() {
        RazorpayPaymentItem initialItem = paymentItem(
                "pay_test_002",
                150000L,
                "created"
        );

        persistenceService.persistPage(
                merchant.getId(),
                List.of(initialItem),
                syncedAt
        );

        Payment original = paymentRepository
                .findByRazorpayPaymentId("pay_test_002")
                .orElseThrow();

        Instant originalCreatedAt = original.getCreatedAt();
        Long originalId = original.getId();

        Instant secondSyncAt = syncedAt.plusSeconds(300);

        RazorpayPaymentItem updatedItem = paymentItem(
                "pay_test_002",
                200000L,
                "captured"
        );

        PaymentSyncPersistenceService.PageResult result =
                persistenceService.persistPage(
                        merchant.getId(),
                        List.of(updatedItem),
                        secondSyncAt
                );

        assertThat(result.created()).isZero();
        assertThat(result.updated()).isEqualTo(1);

        Payment updated = paymentRepository
                .findByRazorpayPaymentId("pay_test_002")
                .orElseThrow();

        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(updated.getId()).isEqualTo(originalId);
        assertThat(updated.getAmount()).isEqualTo(200000L);
        assertThat(updated.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
        assertThat(updated.getLastSyncedAt()).isEqualTo(secondSyncAt);
        assertThat(updated.getMerchant().getId())
                .isEqualTo(merchant.getId());
    }

    @Test
    void persistPage_shouldRejectPaymentOwnedByAnotherMerchant() {
        Merchant anotherMerchant = merchantRepository.saveAndFlush(
                new Merchant(
                        "acc_test_456",
                        "Another Business",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        RazorpayPaymentItem item = paymentItem(
                "pay_test_003",
                150000L,
                "created"
        );

        persistenceService.persistPage(
                merchant.getId(),
                List.of(item),
                syncedAt
        );

        assertThatThrownBy(() ->
                persistenceService.persistPage(
                        anotherMerchant.getId(),
                        List.of(item),
                        syncedAt.plusSeconds(60)
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("another merchant");

        assertThat(paymentRepository.count()).isEqualTo(1);

        Payment saved = paymentRepository
                .findByRazorpayPaymentId("pay_test_003")
                .orElseThrow();

        assertThat(saved.getMerchant().getId())
                .isEqualTo(merchant.getId());

        assertThat(saved.getAmount()).isEqualTo(150000L);
        assertThat(saved.getStatus()).isEqualTo(PaymentStatus.CREATED);
        assertThat(saved.getLastSyncedAt()).isEqualTo(syncedAt);
    }

    @Test
    void persistPage_shouldRollbackAllChangesWhenOnePaymentIsInvalid() {
        RazorpayPaymentItem validItem = paymentItem(
                "pay_test_004",
                150000L,
                "created"
        );

        RazorpayPaymentItem invalidItem = new RazorpayPaymentItem(
                "pay_test_005",
                200000L,
                "USD",
                "created",
                "order_test_005",
                "card",
                false,
                false,
                0L,
                null,
                null,
                "Invalid currency test",
                "test@example.com",
                "9999999999",
                0L,
                0L,
                null,
                null,
                null,
                null,
                Instant.parse("2026-11-17T10:00:00Z").getEpochSecond(),
                null
        );

        assertThatThrownBy(() ->
                persistenceService.persistPage(
                        merchant.getId(),
                        List.of(validItem, invalidItem),
                        syncedAt
                )
        )
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(paymentRepository.count()).isZero();
        assertThat(paymentRepository
                .findByRazorpayPaymentId("pay_test_004"))
                .isEmpty();
    }

    private RazorpayPaymentItem paymentItem(
            String paymentId,
            Long amount,
            String status
    ) {
        return new RazorpayPaymentItem(
                paymentId,
                amount,
                "INR",
                status,
                "order_test_001",
                "card",
                "captured".equals(status),
                false,
                0L,
                null,
                null,
                "Payment sync test",
                "test@example.com",
                "9999999999",
                0L,
                0L,
                null,
                null,
                null,
                null,
                Instant.parse("2026-11-17T10:00:00Z").getEpochSecond(),
                null
        );
    }

    @Test
    void persistPage_shouldRejectDuplicatePaymentIdsWithinSamePage() {
        RazorpayPaymentItem firstItem = paymentItem(
                "pay_test_006",
                150000L,
                "created"
        );

        RazorpayPaymentItem duplicateItem = paymentItem(
                "pay_test_006",
                200000L,
                "captured"
        );

        assertThatThrownBy(() ->
                persistenceService.persistPage(
                        merchant.getId(),
                        List.of(firstItem, duplicateItem),
                        syncedAt
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate Razorpay payment ID");

        assertThat(paymentRepository.count()).isZero();
    }
}
