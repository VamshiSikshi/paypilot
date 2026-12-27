package com.paypilot.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.razorpay.RazorpayConnection;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionRepository;
import com.paypilot.backend.domain.webhook.Webhook;
import com.paypilot.backend.domain.webhook.WebhookRepository;
import com.paypilot.backend.domain.webhook.WebhookService;
import com.paypilot.backend.security.AuthenticatedUserContext;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WebhookControllerTest {

    private static final String SECRET = "whsec_test_secret_key";

    @Mock private WebhookService webhookService;
    @Mock private WebhookRepository webhookRepository;
    @Mock private MerchantRepository merchantRepository;
    @Mock private RazorpayConnectionRepository connectionRepository;
    @Mock private AuthenticatedUserContext authenticatedUserContext;

    private MockMvc mockMvc;
    private WebhookController controller;

    @BeforeEach
    void setUp() {
        controller = new WebhookController(
                webhookService,
                webhookRepository,
                merchantRepository,
                connectionRepository,
                authenticatedUserContext,
                new ObjectMapper(),
                SECRET
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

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

        ResponseEntity<String> res = controller.handleRazorpayWebhook("evt_1", sig, body);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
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

        ResponseEntity<String> res = controller.handleRazorpayWebhook("evt_dup", sig, body);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isEqualTo("duplicate");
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