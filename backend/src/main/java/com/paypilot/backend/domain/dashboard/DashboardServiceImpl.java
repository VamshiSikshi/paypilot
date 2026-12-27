package com.paypilot.backend.domain.dashboard;

import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.domain.dashboard.dto.PaymentStatusBreakdownResponse;
import com.paypilot.backend.domain.dashboard.dto.PaymentSummaryResponse;
import com.paypilot.backend.domain.payment.PaymentRepository;
import com.paypilot.backend.domain.payment.PaymentStatus;
import com.paypilot.backend.domain.payment.dto.PaymentListItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final PaymentRepository paymentRepository;

    public DashboardServiceImpl(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public DashboardOverviewResponse getOverview(Long merchantId) {

        long totalPayments =
                paymentRepository.countByMerchantId(merchantId);

        long successfulPayments =
                paymentRepository.countByMerchantIdAndStatus(
                        merchantId,
                        PaymentStatus.CAPTURED
                );

        long failedPayments =
                paymentRepository.countByMerchantIdAndStatus(
                        merchantId,
                        PaymentStatus.FAILED
                );

        Long capturedAmountInPaise =
                paymentRepository.sumAmountByMerchantIdAndStatus(
                        merchantId,
                        PaymentStatus.CAPTURED
                );

        BigDecimal totalPaymentVolume =
                BigDecimal.valueOf(
                        capturedAmountInPaise == null
                                ? 0L
                                : capturedAmountInPaise,
                        2
                );

        PaymentSummaryResponse paymentSummary =
                new PaymentSummaryResponse(
                        totalPayments,
                        successfulPayments,
                        failedPayments,
                        totalPaymentVolume
                );

        List<PaymentStatusBreakdownResponse> statusBreakdown =
                Arrays.stream(PaymentStatus.values())
                        .map(status -> new PaymentStatusBreakdownResponse(
                                status,
                                paymentRepository.countByMerchantIdAndStatus(
                                        merchantId,
                                        status
                                )
                        ))
                        .toList();

        List<PaymentListItemResponse> recentPayments =
                paymentRepository
                        .findTop5ByMerchantIdOrderByCreatedAtDesc(merchantId)
                        .stream()
                        .map(PaymentListItemResponse::from)
                        .toList();

        return new DashboardOverviewResponse(
                paymentSummary,
                statusBreakdown,
                recentPayments
        );
    }
}