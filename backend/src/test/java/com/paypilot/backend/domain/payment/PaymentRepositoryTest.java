package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.flyway.enabled=false")
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private MerchantRepository merchantRepository;

    @Test
    void shouldFindPaymentByMerchantIdAndRazorpayPaymentId() {
        Merchant merchant = merchantRepository.save(
                new Merchant(
                        "acc_test_123",
                        "Test Business",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        Payment payment = paymentRepository.save(
                new Payment(
                        merchant,
                        "pay_test_123",
                        "order_test_123",
                        150000L,
                        "INR",
                        "card"
                )
        );

        var result = paymentRepository.findByMerchantIdAndRazorpayPaymentId(
                merchant.getId(),
                "pay_test_123"
        );

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(payment.getId());
        assertThat(result.get().getMerchant().getId())
                .isEqualTo(merchant.getId());
        assertThat(result.get().getRazorpayPaymentId())
                .isEqualTo("pay_test_123");
        assertThat(result.get().getAmount()).isEqualTo(150000L);
        assertThat(result.get().getAmountRefunded()).isEqualTo(0L);
        assertThat(result.get().getStatus())
                .isEqualTo(PaymentStatus.CREATED);
        assertThat(result.get().getRefundStatus())
                .isEqualTo(PaymentRefundStatus.NOT_REFUNDED);
        assertThat(result.get().getCaptured())
                .isFalse();
    }

    @Test
    void shouldFindPaymentByMerchantIdAndId() {
        Merchant merchant = merchantRepository.save(
                new Merchant(
                        "acc_payment_lookup",
                        "Payment Lookup Business",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        Payment payment = paymentRepository.save(
                new Payment(
                        merchant,
                        "pay_lookup_123",
                        "order_lookup_123",
                        150000L,
                        "INR",
                        "card"
                )
        );

        var result = paymentRepository.findByMerchantIdAndId(
                merchant.getId(),
                payment.getId()
        );

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(payment.getId());
    }

    @Test
    void shouldNotFindPaymentWhenQueriedByAnotherMerchant() {
        Merchant merchantA = merchantRepository.save(
                new Merchant(
                        "acc_isolation_merchant_a",
                        "Merchant A",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        Merchant merchantB = merchantRepository.save(
                new Merchant(
                        "acc_isolation_merchant_b",
                        "Merchant B",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        Payment paymentB = paymentRepository.save(
                new Payment(
                        merchantB,
                        "pay_isolation_b",
                        "order_isolation_b",
                        250000L,
                        "INR",
                        "card"
                )
        );

        var resultForMerchantA = paymentRepository.findByMerchantIdAndId(
                merchantA.getId(),
                paymentB.getId()
        );

        var resultForMerchantB = paymentRepository.findByMerchantIdAndId(
                merchantB.getId(),
                paymentB.getId()
        );

        assertThat(resultForMerchantA).isEmpty();

        assertThat(resultForMerchantB).isPresent();
        assertThat(resultForMerchantB.get().getMerchant().getId())
                .isEqualTo(merchantB.getId());
    }
}
