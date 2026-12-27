package com.paypilot.backend.controller;

import com.paypilot.backend.domain.dashboard.DashboardService;
import com.paypilot.backend.domain.dashboard.dto.DashboardOverviewResponse;
import com.paypilot.backend.domain.dashboard.dto.PaymentStatusBreakdownResponse;
import com.paypilot.backend.domain.dashboard.dto.PaymentSummaryResponse;
import com.paypilot.backend.domain.payment.PaymentStatus;
import com.paypilot.backend.domain.payment.dto.PaymentListItemResponse;
import com.paypilot.backend.security.AuthenticatedUser;
import com.paypilot.backend.security.AuthenticatedUserContext;
import com.paypilot.backend.security.JwtAuthenticationFilter;
import com.paypilot.backend.domain.user.UserRole;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@AutoConfigureMockMvc(addFilters = false)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private AuthenticatedUserContext authenticatedUserContext;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldReturnDashboardOverviewForAuthenticatedMerchant()
            throws Exception {

        Long merchantId = 10L;

        given(authenticatedUserContext.getCurrentUser())
                .willReturn(new AuthenticatedUser(
                        5L,
                        merchantId,
                        UserRole.OWNER
                ));

        List<PaymentStatusBreakdownResponse> breakdown =
                Arrays.stream(PaymentStatus.values())
                        .map(status ->
                                new PaymentStatusBreakdownResponse(status, 0L)
                        )
                        .toList();

        DashboardOverviewResponse response =
                new DashboardOverviewResponse(
                        new PaymentSummaryResponse(
                                10L,
                                7L,
                                2L,
                                new BigDecimal("15000.00")
                        ),
                        breakdown,
                        List.<PaymentListItemResponse>of()
                );

        given(dashboardService.getOverview(merchantId))
                .willReturn(response);

        mockMvc.perform(get("/api/v1/dashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentSummary.totalPayments")
                        .value(10))
                .andExpect(jsonPath("$.paymentSummary.successfulPayments")
                        .value(7))
                .andExpect(jsonPath("$.paymentSummary.failedPayments")
                        .value(2))
                .andExpect(jsonPath("$.paymentSummary.totalPaymentVolume")
                        .value(15000.00))
                .andExpect(jsonPath("$.statusBreakdown.length()")
                        .value(5))
                .andExpect(jsonPath("$.recentPayments.length()")
                        .value(0));

        then(dashboardService).should()
                .getOverview(merchantId);
    }
}