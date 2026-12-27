package com.paypilot.backend.domain.payment;

import com.paypilot.backend.client.RazorpayPaymentClient;
import com.paypilot.backend.domain.payment.dto.PaymentSyncResponse;
import com.paypilot.backend.domain.razorpay.RazorpayConnection;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionService;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionStatus;
import com.paypilot.backend.domain.razorpay.RazorpayTokenStorageService;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;
import com.paypilot.backend.domain.sync.SyncJobLifecycleService;
import com.paypilot.backend.domain.sync.SyncJobStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

@Service
public class PaymentSyncOrchestrationService {

    private static final int PAGE_SIZE = 100;
    private static final Duration INITIAL_SYNC_WINDOW =
            Duration.ofDays(90);
    private static final Duration SYNC_OVERLAP =
            Duration.ofMinutes(5);

    private final RazorpayConnectionService connectionService;
    private final RazorpayTokenStorageService tokenStorageService;
    private final RazorpayPaymentClient paymentClient;
    private final PaymentSyncPersistenceService persistenceService;
    private final SyncJobLifecycleService syncJobLifecycleService;
    private final String syncMode;

    public PaymentSyncOrchestrationService(
            RazorpayConnectionService connectionService,
            RazorpayTokenStorageService tokenStorageService,
            RazorpayPaymentClient paymentClient,
            PaymentSyncPersistenceService persistenceService,
            SyncJobLifecycleService syncJobLifecycleService,
            @Value("${paypilot.razorpay.sync.mode:fixture}") String syncMode
    ) {
        this.connectionService = Objects.requireNonNull(connectionService);
        this.tokenStorageService = Objects.requireNonNull(tokenStorageService);
        this.paymentClient = Objects.requireNonNull(paymentClient);
        this.persistenceService = Objects.requireNonNull(persistenceService);
        this.syncJobLifecycleService =
                Objects.requireNonNull(syncJobLifecycleService);
        this.syncMode = syncMode;
    }

    public PaymentSyncResponse syncPayments(Long merchantId) {

        Instant startedAt = Instant.now();

        Long jobId;

        try {
            jobId = syncJobLifecycleService.createPaymentSyncJob(merchantId);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalStateException(
                    "A payment synchronization is already active for this merchant"
            );
        }

        syncJobLifecycleService.markRunning(jobId, startedAt);

        int fetched = 0;
        int created = 0;
        int updated = 0;

        // Preserve the previous successful checkpoint.
        Instant previousLastSyncedAt = null;

        try {
            RazorpayConnection connection =
                    connectionService.getConnection(merchantId);

            previousLastSyncedAt = connection.getLastSyncedAt();

            validateConnection(connection);

            String accessToken = isFixtureMode()
                    ? "fixture-token"
                    : tokenStorageService.retrieveAccessToken(
                    merchantId,
                    connection.getAccessTokenReference()
            );

            Instant to = Instant.now();

            Instant from = previousLastSyncedAt == null
                    ? to.minus(INITIAL_SYNC_WINDOW)
                    : previousLastSyncedAt.minus(SYNC_OVERLAP);

            int skip = 0;

            while (true) {
                RazorpayPaymentCollection collection =
                        paymentClient.fetchPayments(
                                accessToken,
                                from,
                                to,
                                PAGE_SIZE,
                                skip
                        );

                int pageSize = collection.items().size();
                fetched += pageSize;

                PaymentSyncPersistenceService.PageResult pageResult =
                        persistenceService.persistPage(
                                merchantId,
                                collection.items(),
                                Instant.now()
                        );

                created += pageResult.created();
                updated += pageResult.updated();

                if (pageSize < PAGE_SIZE) {
                    break;
                }

                skip += pageSize;
            }

            Instant completedAt = Instant.now();

            RazorpayConnection updatedConnection =
                    syncJobLifecycleService.completePaymentSync(
                            jobId,
                            merchantId,
                            fetched,
                            created,
                            updated,
                            completedAt
                    );

            return new PaymentSyncResponse(
                    jobId,
                    SyncJobStatus.COMPLETED,
                    fetched,
                    created,
                    updated,
                    startedAt,
                    completedAt,
                    updatedConnection.getLastSyncedAt(),
                    "Payment synchronization completed successfully"
            );

        } catch (RuntimeException exception) {

            Instant failedAt = Instant.now();

            syncJobLifecycleService.markFailed(
                    jobId,
                    fetched,
                    created,
                    updated,
                    "Payment synchronization failed",
                    failedAt
            );

            return new PaymentSyncResponse(
                    jobId,
                    SyncJobStatus.FAILED,
                    fetched,
                    created,
                    updated,
                    startedAt,
                    failedAt,
                    previousLastSyncedAt,
                    "Payment synchronization failed. Check sync history for details."
            );
        }
    }

    private boolean isFixtureMode() {
        return "fixture".equalsIgnoreCase(syncMode);
    }

    private void validateConnection(RazorpayConnection connection) {
        if (isFixtureMode()) {
            return;
        }

        if (connection.getStatus() != RazorpayConnectionStatus.CONNECTED) {
            throw new IllegalStateException(
                    "Razorpay connection is not active"
            );
        }

        Instant expiry = connection.getTokenExpiresAt();

        if (expiry == null || !expiry.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Razorpay access token has expired or has no expiry information"
            );
        }

        if (connection.getAccessTokenReference() == null
                || connection.getAccessTokenReference().isBlank()) {
            throw new IllegalStateException(
                    "Razorpay access token reference is missing"
            );
        }
    }
}