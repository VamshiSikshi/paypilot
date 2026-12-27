package com.paypilot.backend.controller;

import com.paypilot.backend.client.RazorpayPaymentClient;
import com.paypilot.backend.domain.payment.PaymentService;
import com.paypilot.backend.domain.payment.PaymentSyncOrchestrationService;
import com.paypilot.backend.domain.payment.dto.PaymentResponse;
import com.paypilot.backend.domain.payment.dto.PaymentSyncResponse;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionService;
import com.paypilot.backend.domain.razorpay.RazorpayTokenStorageService;
import com.paypilot.backend.domain.sync.SyncJobLifecycleService;
import com.paypilot.backend.domain.payment.PaymentSyncPersistenceService;
import com.paypilot.backend.security.AuthenticatedUser;
import com.paypilot.backend.security.AuthenticatedUserContext;
import com.paypilot.backend.security.JwtAuthenticationFilter;
import com.paypilot.backend.domain.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.paypilot.backend.exception.ResourceNotFoundException;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private PaymentSyncOrchestrationService paymentSyncOrchestrationService;

    @MockitoBean
    private AuthenticatedUserContext authenticatedUserContext;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // Dependencies required by the orchestration service's application context.
    @MockitoBean
    private RazorpayConnectionService connectionService;

    @MockitoBean
    private RazorpayTokenStorageService tokenStorageService;

    @MockitoBean
    private RazorpayPaymentClient paymentClient;

    @MockitoBean
    private PaymentSyncPersistenceService persistenceService;

    @MockitoBean
    private SyncJobLifecycleService syncJobLifecycleService;

    @Test
    void shouldReturnPaymentForAuthenticatedMerchant() throws Exception {
        Long merchantId = 10L;
        Long paymentId = 25L;

        given(authenticatedUserContext.getCurrentUser())
                .willReturn(new AuthenticatedUser(
                        5L, merchantId, UserRole.OWNER
                ));

        given(paymentService.getPayment(merchantId, paymentId))
                .willReturn(new PaymentResponse(
                        paymentId,
                        merchantId,
                        "pay_test123",
                        "order_test123",
                        new BigDecimal("150.00"),
                        "INR",
                        null,
                        "card",
                        Instant.parse("2026-10-11T04:00:00Z"),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        Instant.parse("2026-10-11T04:00:00Z"),
                        Instant.parse("2026-10-11T04:00:00Z"),
                        null,
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        true,
                        false,
                        "Test payment",
                        null
                ));

        mockMvc.perform(get("/api/v1/payments/{paymentId}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId))
                .andExpect(jsonPath("$.merchantId").value(merchantId))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.currency").value("INR"));

        then(paymentService).should()
                .getPayment(merchantId, paymentId);
    }

    @Test
    void shouldReturn404WhenPaymentIsNotFound() throws Exception {
        Long merchantId = 10L;
        Long paymentId = 999L;

        given(authenticatedUserContext.getCurrentUser())
                .willReturn(new AuthenticatedUser(
                        5L, merchantId, UserRole.OWNER
                ));

        given(paymentService.getPayment(merchantId, paymentId))
                .willThrow(new ResourceNotFoundException(
                        "Payment not found: " + paymentId
                ));

        mockMvc.perform(get("/api/v1/payments/{paymentId}", paymentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Payment not found: " + paymentId));
    }

    @Test
    void shouldSyncPaymentsForAuthenticatedMerchant() throws Exception {
        Long merchantId = 10L;
        Long jobId = 100L;

        Instant startedAt = Instant.parse("2026-11-17T15:00:00Z");
        Instant completedAt = Instant.parse("2026-11-17T15:01:00Z");

        given(authenticatedUserContext.getCurrentUser())
                .willReturn(new AuthenticatedUser(
                        5L, merchantId, UserRole.OWNER
                ));

        given(paymentSyncOrchestrationService.syncPayments(merchantId))
                .willReturn(new PaymentSyncResponse(
                        jobId,
                        com.paypilot.backend.domain.sync.SyncJobStatus.COMPLETED,
                        25,
                        20,
                        5,
                        startedAt,
                        completedAt,
                        completedAt,
                        "Payment synchronization completed successfully"
                ));

        mockMvc.perform(post("/api/v1/payments/sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncJobId").value(jobId))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.fetched").value(25))
                .andExpect(jsonPath("$.created").value(20))
                .andExpect(jsonPath("$.updated").value(5))
                .andExpect(jsonPath("$.message")
                        .value("Payment synchronization completed successfully"));

        then(paymentSyncOrchestrationService).should()
                .syncPayments(merchantId);
    }
}