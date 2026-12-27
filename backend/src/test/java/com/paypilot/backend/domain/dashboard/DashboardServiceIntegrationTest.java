package com.paypilot.backend.domain.dashboard;

import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.payment.PaymentSyncPersistenceService;
import com.paypilot.backend.domain.payment.PaymentStatus;
import com.paypilot.backend.domain.payment.RazorpayPaymentMapper;
import com.paypilot.backend.domain.payment.PaymentRepository;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.flyway.enabled=false")
@Import({
        DashboardServiceImpl.class,
        PaymentSyncPersistenceService.class,
        RazorpayPaymentMapper.class
})
class DashboardServiceIntegrationTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private PaymentSyncPersistenceService persistenceService;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    private final Instant syncedAt =
            Instant.parse("2026-11-22T10:00:00Z");

    @Test
    void shouldIsolateDashboardDataBetweenMerchants() {

        Merchant merchantA = createMerchant(
                "acc_dashboard_merchant_a",
                "Dashboard Merchant A"
        );

        Merchant merchantB = createMerchant(
                "acc_dashboard_merchant_b",
                "Dashboard Merchant B"
        );

        // Merchant A: 3 payments, 2 captured, 1 failed.
        persistenceService.persistPage(
                merchantA.getId(),
                List.of(
                        paymentItem("pay_dashboard_a1", 50000L, "captured"),
                        paymentItem("pay_dashboard_a2", 100000L, "captured"),
                        paymentItem("pay_dashboard_a3", 70000L, "failed")
                ),
                syncedAt
        );

        // Merchant B: 2 payments, 1 captured, 1 failed.
        persistenceService.persistPage(
                merchantB.getId(),
                List.of(
                        paymentItem("pay_dashboard_b1", 200000L, "captured"),
                        paymentItem("pay_dashboard_b2", 300000L, "failed")
                ),
                syncedAt
        );

        DashboardOverviewResponse dashboardA =
                dashboardService.getOverview(merchantA.getId());

        DashboardOverviewResponse dashboardB =
                dashboardService.getOverview(merchantB.getId());

        // Merchant A assertions.
        assertThat(dashboardA.paymentSummary().totalPayments())
                .isEqualTo(3);

        assertThat(dashboardA.paymentSummary().successfulPayments())
                .isEqualTo(2);

        assertThat(dashboardA.paymentSummary().failedPayments())
                .isEqualTo(1);

        assertThat(dashboardA.paymentSummary().totalPaymentVolume())
                .isEqualByComparingTo("1500.00");

        assertThat(dashboardA.recentPayments())
                .hasSize(3);

        // Merchant B assertions.
        assertThat(dashboardB.paymentSummary().totalPayments())
                .isEqualTo(2);

        assertThat(dashboardB.paymentSummary().successfulPayments())
                .isEqualTo(1);

        assertThat(dashboardB.paymentSummary().failedPayments())
                .isEqualTo(1);

        assertThat(dashboardB.paymentSummary().totalPaymentVolume())
                .isEqualByComparingTo("2000.00");

        assertThat(dashboardB.recentPayments())
                .hasSize(2);

        // Verify total database records.
        assertThat(paymentRepository.count()).isEqualTo(5);
    }

    private Merchant createMerchant(
            String razorpayAccountId,
            String businessName
    ) {
        return merchantRepository.saveAndFlush(
                new Merchant(
                        razorpayAccountId,
                        businessName,
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );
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
                "order_dashboard_test",
                "card",
                "captured".equals(status),
                false,
                0L,
                null,
                null,
                "Dashboard isolation test",
                "test@example.com",
                "9999999999",
                0L,
                0L,
                null,
                null,
                null,
                null,
                Instant.parse("2026-11-17T10:00:00Z")
                        .getEpochSecond(),
                null
        );
    }
}
