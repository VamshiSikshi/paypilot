package com.paypilot.backend.controller;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.razorpay.RazorpayConnection;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionRepository;
import com.paypilot.backend.domain.webhook.Webhook;
import com.paypilot.backend.domain.webhook.WebhookRepository;
import com.paypilot.backend.domain.webhook.WebhookService;
import com.paypilot.backend.config.SecurityConfig;
import com.paypilot.backend.security.AuthenticatedUserContext;
import com.paypilot.backend.security.JwtAuthenticationFilter;
import com.paypilot.backend.security.RateLimitFilter;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WebhookController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "PAYPILOT_RAZORPAY_WEBHOOK_SECRET=whsec_test_secret_key",
        "paypilot.razorpay.webhook-secret=${PAYPILOT_RAZORPAY_WEBHOOK_SECRET}"
})
class WebhookControllerTest {

    private static final String SECRET = "whsec_test_secret_key";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private WebhookService webhookService;
    @MockitoBean private WebhookRepository webhookRepository;
    @MockitoBean private MerchantRepository merchantRepository;
    @MockitoBean private RazorpayConnectionRepository connectionRepository;
    @MockitoBean private AuthenticatedUserContext authenticatedUserContext;
    @MockitoBean private JwtAuthenticationFilter jwtAuthenticationFilter;
    @MockitoBean private RateLimitFilter rateLimitFilter;

    @Test
    void shouldRejectMissingOrInvalidSignature() throws Exception {
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "invalid_sig")
                        .content(body))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(webhookRepository);
    }

    @Test
    void shouldAcceptValidSignatureAndPersistWebhook() throws Exception {
        String payload = """
                {"event":"payment.captured","event_id":"evt_1","account_id":"acc_1"}
                """;
        byte[] body = payload.getBytes(StandardCharsets.UTF_8);
        String sig = hmacSha256Hex(body, SECRET);

        Merchant merchant = mock(Merchant.class);
        when(merchant.getId()).thenReturn(9L);

        RazorpayConnection connection = mock(RazorpayConnection.class);
        when(connection.getMerchant()).thenReturn(merchant);
        when(connectionRepository.findByExternalAccountId("acc_1"))
                .thenReturn(Optional.of(connection));
        when(webhookRepository.findByMerchantIdAndEventId(9L, "evt_1"))
                .thenReturn(Optional.empty());
        when(webhookRepository.saveAndFlush(any(Webhook.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_1")
                        .header("X-Razorpay-Signature", sig)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(content().string("accepted"));
        verify(webhookRepository).saveAndFlush(any(Webhook.class));
    }

    @Test
    void shouldReturnOkOnDuplicateEventRetry() throws Exception {
        String payload = """
                {"event":"payment.captured","event_id":"evt_dup","account_id":"acc_1"}
                """;
        byte[] body = payload.getBytes(StandardCharsets.UTF_8);
        String sig = hmacSha256Hex(body, SECRET);

        Merchant merchant = mock(Merchant.class);
        when(merchant.getId()).thenReturn(9L);

        RazorpayConnection connection = mock(RazorpayConnection.class);
        when(connection.getMerchant()).thenReturn(merchant);
        when(connectionRepository.findByExternalAccountId("acc_1"))
                .thenReturn(Optional.of(connection));
        when(webhookRepository.findByMerchantIdAndEventId(9L, "evt_dup"))
                .thenReturn(Optional.empty());
        when(webhookRepository.saveAndFlush(any(Webhook.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_dup")
                        .header("X-Razorpay-Signature", sig)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().string("duplicate"));
    }

    @Test
    void shouldAcceptValidSignatureRejectInvalidSignatureAndNotPersistReplayTwice() throws Exception {
        byte[] body = """
                {"event":"payment.captured","event_id":"evt_replay","account_id":"acc_1"}
                """.getBytes(StandardCharsets.UTF_8);
        String signature = hmacSha256Hex(body, SECRET);

        Merchant merchant = mock(Merchant.class);
        when(merchant.getId()).thenReturn(9L);
        RazorpayConnection connection = mock(RazorpayConnection.class);
        when(connection.getMerchant()).thenReturn(merchant);
        when(connectionRepository.findByExternalAccountId("acc_1"))
                .thenReturn(Optional.of(connection));

        AtomicReference<Webhook> persisted = new AtomicReference<>();
        when(webhookRepository.findByMerchantIdAndEventId(9L, "evt_replay"))
                .thenAnswer(invocation -> Optional.ofNullable(persisted.get()));
        when(webhookRepository.saveAndFlush(any(Webhook.class)))
                .thenAnswer(invocation -> {
                    Webhook webhook = invocation.getArgument(0);
                    persisted.set(webhook);
                    return webhook;
                });

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_replay")
                        .header("X-Razorpay-Signature", signature)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(content().string("accepted"));

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_replay")
                        .header("X-Razorpay-Signature", "0".repeat(64))
                        .content(body))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Event-Id", "evt_replay")
                        .header("X-Razorpay-Signature", signature)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(content().string("duplicate"));

        assertThat(persisted.get()).isNotNull();
        assertThat(persisted.get().getEventId()).isEqualTo("evt_replay");
        verify(webhookRepository, times(1)).saveAndFlush(any(Webhook.class));
        verify(webhookRepository, times(2)).findByMerchantIdAndEventId(9L, "evt_replay");
        verifyNoInteractions(webhookService);
    }

    private static String hmacSha256Hex(byte[] payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(payload);
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
