package com.paypilot.backend.controller;

import com.paypilot.backend.domain.payment.PaymentService;
import com.paypilot.backend.domain.payment.PaymentSyncOrchestrationService;
import com.paypilot.backend.domain.payment.dto.PaymentResponse;
import com.paypilot.backend.domain.payment.dto.PaymentSyncResponse;
import com.paypilot.backend.security.AuthenticatedUser;
import com.paypilot.backend.security.AuthenticatedUserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.paypilot.backend.domain.payment.PaymentStatus;
import com.paypilot.backend.domain.payment.dto.PaymentPageResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentSyncOrchestrationService paymentSyncOrchestrationService;
    private final AuthenticatedUserContext authenticatedUserContext;

    public PaymentController(
            PaymentService paymentService,
            PaymentSyncOrchestrationService paymentSyncOrchestrationService,
            AuthenticatedUserContext authenticatedUserContext
    ) {
        this.paymentService = paymentService;
        this.paymentSyncOrchestrationService = paymentSyncOrchestrationService;
        this.authenticatedUserContext = authenticatedUserContext;
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(
            @PathVariable Long paymentId
    ) {
        AuthenticatedUser user =
                authenticatedUserContext.getCurrentUser();

        return paymentService.getPayment(
                user.merchantId(),
                paymentId
        );
    }

    @PostMapping("/sync")
    public PaymentSyncResponse syncPayments() {
        AuthenticatedUser user =
                authenticatedUserContext.getCurrentUser();

        return paymentSyncOrchestrationService.syncPayments(
                user.merchantId()
        );
    }

    @GetMapping
    public PaymentPageResponse getPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to
    ) {
        AuthenticatedUser user =
                authenticatedUserContext.getCurrentUser();

        return paymentService.getPayments(
                user.merchantId(),
                page,
                size,
                status,
                from,
                to
        );
    }
}