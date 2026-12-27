package com.paypilot.backend.domain.payment;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.Set;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class PaymentSyncPersistenceService {

    private final PaymentRepository paymentRepository;
    private final MerchantRepository merchantRepository;
    private final RazorpayPaymentMapper paymentMapper;

    public PaymentSyncPersistenceService(
            PaymentRepository paymentRepository,
            MerchantRepository merchantRepository,
            RazorpayPaymentMapper paymentMapper
    ) {
        this.paymentRepository = paymentRepository;
        this.merchantRepository = merchantRepository;
        this.paymentMapper = paymentMapper;
    }

    @Transactional
    public PageResult persistPage(
            Long merchantId,
            List<RazorpayPaymentItem> items,
            Instant syncedAt
    ) {
        Set<String> processedPaymentIds = new HashSet<>();
        Objects.requireNonNull(merchantId, "Merchant ID is required");
        Objects.requireNonNull(items, "Payment items are required");
        Objects.requireNonNull(syncedAt, "Sync timestamp is required");

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new IllegalStateException(
                        "Merchant not found"
                ));

        int created = 0;
        int updated = 0;

        for (RazorpayPaymentItem item : items) {

            if (item == null || item.id() == null
                    || item.id().isBlank()) {
                throw new IllegalArgumentException(
                        "Razorpay payment ID is required"
                );
            }

            if (!processedPaymentIds.add(item.id())) {
                throw new IllegalArgumentException(
                        "Duplicate Razorpay payment ID in page"
                );
            }

            var existing = paymentRepository.findByRazorpayPaymentId(
                    item.id()
            );

            if (existing.isPresent()) {
                Payment payment = existing.get();

                if (!payment.getMerchant().getId().equals(merchantId)) {
                    throw new IllegalStateException(
                            "Razorpay payment is already associated "
                                    + "with another merchant"
                    );
                }
                paymentMapper.update(payment, item, syncedAt);
                updated++;

            } else {
                Payment payment = paymentMapper.create(
                        merchant,
                        item,
                        syncedAt
                );

                paymentRepository.save(payment);
                created++;
            }
        }

        // Force DB constraints to be checked within this page transaction.
        paymentRepository.flush();

        return new PageResult(created, updated);
    }

    public record PageResult(int created, int updated) {
    }
}