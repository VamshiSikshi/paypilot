package com.paypilot.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.razorpay.RazorpayConnection;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionRepository;
import com.paypilot.backend.domain.webhook.Webhook;
import com.paypilot.backend.domain.webhook.WebhookRepository;
import com.paypilot.backend.domain.webhook.WebhookService;
import com.paypilot.backend.domain.webhook.dto.WebhookResponse;
import com.paypilot.backend.security.AuthenticatedUserContext;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private final WebhookService webhookService;
    private final WebhookRepository webhookRepository;
    private final MerchantRepository merchantRepository;
    private final RazorpayConnectionRepository connectionRepository;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;
    private final AuthenticatedUserContext authenticatedUserContext;

    public WebhookController(
            WebhookService webhookService,
            WebhookRepository webhookRepository,
            MerchantRepository merchantRepository,
            RazorpayConnectionRepository connectionRepository,
            AuthenticatedUserContext authenticatedUserContext,
            ObjectMapper objectMapper,
            @Value("${paypilot.razorpay.webhook-secret:}") String webhookSecret
    ) {
        this.webhookService = webhookService;
        this.webhookRepository = webhookRepository;
        this.merchantRepository = merchantRepository;
        this.connectionRepository = connectionRepository;
        this.authenticatedUserContext = authenticatedUserContext;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    @GetMapping("/{webhookId}")
    public ResponseEntity<WebhookResponse> getWebhook(@PathVariable Long webhookId) {
        Long merchantId = authenticatedUserContext.getCurrentUser().merchantId();
        return ResponseEntity.ok(webhookService.getWebhook(merchantId, webhookId));
    }

    @PostMapping("/razorpay")
    public ResponseEntity<String> handleRazorpayWebhook(
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventIdHeader,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ) {
        if (webhookSecret == null || webhookSecret.isBlank()
                || signature == null || signature.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid signature");
        }

        String expectedHex = hmacSha256Hex(rawBody, webhookSecret);
        byte[] actualBytes = signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedHex.getBytes(StandardCharsets.UTF_8), actualBytes)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Signature mismatch");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body("Invalid JSON payload");
        }

        String eventType = root.path("event").asText("");
        String eventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader.trim()
                : root.path("event_id").asText("");
        if (eventType.isBlank() || eventId.isBlank()) {
            return ResponseEntity.badRequest().body("Missing event or event ID");
        }

        String accountId = root.path("account_id").asText("");
        Optional<Merchant> merchantOpt = resolveMerchant(accountId);
        if (merchantOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body("Ignored: unknown merchant");
        }

        Merchant merchant = merchantOpt.get();
        if (webhookRepository.findByMerchantIdAndEventId(merchant.getId(), eventId).isPresent()) {
            return ResponseEntity.ok("duplicate");
        }

        Webhook webhook = new Webhook(
                merchant,
                eventId,
                eventType,
                new String(rawBody, StandardCharsets.UTF_8),
                signature.trim()
        );

        try {
            webhookRepository.saveAndFlush(webhook);
        } catch (DataIntegrityViolationException duplicate) {
            return ResponseEntity.ok("duplicate");
        }

        return ResponseEntity.accepted().body("accepted");
    }

    private Optional<Merchant> resolveMerchant(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return Optional.empty();
        }
        return connectionRepository.findByExternalAccountId(accountId)
                .map(RazorpayConnection::getMerchant)
                .or(() -> merchantRepository.findById(parseMerchantFallback(accountId)));
    }

    private Long parseMerchantFallback(String accountId) {
        return -1L;
    }

    private String hmacSha256Hex(byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", ex);
        }
    }
}