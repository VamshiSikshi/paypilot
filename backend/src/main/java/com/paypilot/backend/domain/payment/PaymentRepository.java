package com.paypilot.backend.domain.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;

import java.time.Instant;

import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, Long>,
        JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByMerchantIdAndRazorpayPaymentId(
            Long merchantId,
            String razorpayPaymentId
    );

    Optional<Payment> findByMerchantIdAndId(
            Long merchantId,
            Long paymentId
    );

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    @Query("""
        SELECT p
        FROM Payment p
        WHERE p.merchant.id = :merchantId
          AND (:status IS NULL OR p.status = :status)
          AND (:from IS NULL OR p.createdAt >= :from)
          AND (:to IS NULL OR p.createdAt <= :to)
        """)
    Page<Payment> findPaymentsForMerchant(
            @Param("merchantId") Long merchantId,
            @Param("status") PaymentStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );

    long countByMerchantId(Long merchantId);

    long countByMerchantIdAndStatus(
            Long merchantId,
            PaymentStatus status
    );

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.merchant.id = :merchantId
        AND p.status = :status
        """)
    Long sumAmountByMerchantIdAndStatus(
            @Param("merchantId") Long merchantId,
            @Param("status") PaymentStatus status
    );

    List<Payment> findTop5ByMerchantIdOrderByCreatedAtDesc(
            Long merchantId
    );
}