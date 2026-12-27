package com.paypilot.backend.domain.dashboard;

import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.domain.payment.PaymentRepository;
import com.paypilot.backend.domain.payment.PaymentStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    @Test
    void shouldReturnOverviewForMerchant() {
        Long merchantId = 10L;

        given(paymentRepository.countByMerchantId(merchantId))
                .willReturn(10L);

        given(paymentRepository.countByMerchantIdAndStatus(
                merchantId, PaymentStatus.CAPTURED))
                .willReturn(7L);

        given(paymentRepository.countByMerchantIdAndStatus(
                merchantId, PaymentStatus.FAILED))
                .willReturn(2L);

        given(paymentRepository.sumAmountByMerchantIdAndStatus(
                merchantId, PaymentStatus.CAPTURED))
                .willReturn(1500000L);

        for (PaymentStatus status : PaymentStatus.values()) {
            if (status != PaymentStatus.CAPTURED
                    && status != PaymentStatus.FAILED) {
                given(paymentRepository.countByMerchantIdAndStatus(
                        merchantId, status))
                        .willReturn(0L);
            }
        }

        given(paymentRepository
                .findTop5ByMerchantIdOrderByCreatedAtDesc(merchantId))
                .willReturn(List.of());

        DashboardOverviewResponse response =
                dashboardService.getOverview(merchantId);

        assertThat(response.paymentSummary().totalPayments())
                .isEqualTo(10);

        assertThat(response.paymentSummary().successfulPayments())
                .isEqualTo(7);

        assertThat(response.paymentSummary().failedPayments())
                .isEqualTo(2);

        assertThat(response.paymentSummary().totalPaymentVolume())
                .isEqualByComparingTo("15000.00");

        assertThat(response.statusBreakdown())
                .hasSize(5);

        assertThat(response.recentPayments())
                .isEmpty();
    }

    @Test
    void shouldReturnZeroVolumeWhenNoCapturedAmountExists() {
        Long merchantId = 20L;

        given(paymentRepository.countByMerchantId(merchantId))
                .willReturn(0L);

        for (PaymentStatus status : PaymentStatus.values()) {
            given(paymentRepository.countByMerchantIdAndStatus(
                    merchantId, status))
                    .willReturn(0L);
        }

        given(paymentRepository.sumAmountByMerchantIdAndStatus(
                merchantId, PaymentStatus.CAPTURED))
                .willReturn(null);

        given(paymentRepository
                .findTop5ByMerchantIdOrderByCreatedAtDesc(merchantId))
                .willReturn(List.of());

        DashboardOverviewResponse response =
                dashboardService.getOverview(merchantId);

        assertThat(response.paymentSummary().totalPaymentVolume())
                .isEqualByComparingTo("0.00");
    }
}