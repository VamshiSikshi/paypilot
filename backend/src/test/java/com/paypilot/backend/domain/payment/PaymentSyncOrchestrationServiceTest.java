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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentSyncOrchestrationServiceTest {

    @Mock
    private RazorpayConnectionService connectionService;

    @Mock
    private RazorpayTokenStorageService tokenStorageService;

    @Mock
    private RazorpayPaymentClient paymentClient;

    @Mock
    private PaymentSyncPersistenceService persistenceService;

    @Mock
    private SyncJobLifecycleService syncJobLifecycleService;

    @Mock
    private RazorpayConnection connection;

    private PaymentSyncOrchestrationService orchestrationService;

    private static final Long MERCHANT_ID = 1L;
    private static final Long JOB_ID = 10L;
    private static final String ACCESS_TOKEN = "test-access-token";

    @BeforeEach
    void setUp() {
        orchestrationService = new PaymentSyncOrchestrationService(
                connectionService,
                tokenStorageService,
                paymentClient,
                persistenceService,
                syncJobLifecycleService,
                "live"
        );
    }

    private void mockValidConnection(Instant lastSyncedAt) {
        when(connectionService.getConnection(MERCHANT_ID))
                .thenReturn(connection);

        when(connection.getStatus())
                .thenReturn(RazorpayConnectionStatus.CONNECTED);

        when(connection.getTokenExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(connection.getAccessTokenReference())
                .thenReturn("razorpay-oauth-token:1");

        when(connection.getLastSyncedAt())
                .thenReturn(lastSyncedAt);

        when(tokenStorageService.retrieveAccessToken(
                MERCHANT_ID,
                "razorpay-oauth-token:1"
        )).thenReturn(ACCESS_TOKEN);
    }

    private void mockJobCreation() {
        when(syncJobLifecycleService.createPaymentSyncJob(MERCHANT_ID))
                .thenReturn(JOB_ID);
    }

    private RazorpayPaymentCollection collection(
            List<com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem> items
    ) {
        return new RazorpayPaymentCollection(
                "collection",
                items.size(),
                items
        );
    }

    @Test
    void syncPayments_shouldCompleteSuccessfully() {
        mockJobCreation();
        mockValidConnection(null);

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(0)
        )).thenReturn(collection(List.of()));

        when(persistenceService.persistPage(
                eq(MERCHANT_ID),
                anyList(),
                any(Instant.class)
        )).thenReturn(
                new PaymentSyncPersistenceService.PageResult(0, 0)
        );

        when(syncJobLifecycleService.completePaymentSync(
                eq(JOB_ID),
                eq(MERCHANT_ID),
                eq(0),
                eq(0),
                eq(0),
                any(Instant.class)
        )).thenAnswer(invocation -> {
            Instant completedAt = invocation.getArgument(5);
            when(connection.getLastSyncedAt()).thenReturn(completedAt);
            return connection;
        });

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.COMPLETED, response.status());
        assertEquals(0, response.fetched());
        assertEquals(0, response.created());
        assertEquals(0, response.updated());

        verify(syncJobLifecycleService).completePaymentSync(
                eq(JOB_ID),
                eq(MERCHANT_ID),
                eq(0),
                eq(0),
                eq(0),
                any(Instant.class)
        );

        verify(connectionService, never()).recordSuccessfulSync(
                anyLong(), any(Instant.class)
        );
    }

    @Test
    void syncPayments_shouldFetchMultiplePages() {
        mockJobCreation();
        mockValidConnection(null);

        List<com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem>
                fullPage = new ArrayList<>(
                Collections.nCopies(100, null)
        );

        List<com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem>
                lastPage = List.of();

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(0)
        )).thenReturn(collection(fullPage));

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(100)
        )).thenReturn(collection(lastPage));

        when(persistenceService.persistPage(
                eq(MERCHANT_ID),
                anyList(),
                any(Instant.class)
        )).thenReturn(
                new PaymentSyncPersistenceService.PageResult(0, 0)
        );

        when(syncJobLifecycleService.completePaymentSync(
                eq(JOB_ID),
                eq(MERCHANT_ID),
                eq(100),
                eq(0),
                eq(0),
                any(Instant.class)
        )).thenReturn(connection);

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.COMPLETED, response.status());
        assertEquals(100, response.fetched());

        verify(paymentClient, times(2)).fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                anyInt()
        );

        verify(syncJobLifecycleService).completePaymentSync(
                eq(JOB_ID),
                eq(MERCHANT_ID),
                eq(100),
                eq(0),
                eq(0),
                any(Instant.class)
        );
    }

    @Test
    void syncPayments_shouldFailWhenConnectionIsExpired() {
        mockJobCreation();

        when(connectionService.getConnection(MERCHANT_ID))
                .thenReturn(connection);

        when(connection.getStatus())
                .thenReturn(RazorpayConnectionStatus.CONNECTED);

        when(connection.getTokenExpiresAt())
                .thenReturn(Instant.now().minusSeconds(60));

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, response.status());

        verify(syncJobLifecycleService).markFailed(
                eq(JOB_ID),
                eq(0),
                eq(0),
                eq(0),
                anyString(),
                any(Instant.class)
        );

        verifyNoInteractions(paymentClient);
    }

    @Test
    void syncPayments_shouldPreservePreviousCheckpointOnFailure() {
        Instant previousCheckpoint =
                Instant.parse("2026-11-10T10:00:00Z");

        mockJobCreation();
        mockValidConnection(previousCheckpoint);

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(0)
        )).thenThrow(new RuntimeException("Upstream failure"));

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, response.status());
        assertEquals(previousCheckpoint, response.lastSyncedAt());

        verify(syncJobLifecycleService, never()).completePaymentSync(
                anyLong(),
                anyLong(),
                anyInt(),
                anyInt(),
                anyInt(),
                any(Instant.class)
        );
    }

    @Test
    void syncPayments_shouldRejectConcurrentSync() {
        when(syncJobLifecycleService.createPaymentSyncJob(MERCHANT_ID))
                .thenThrow(new DataIntegrityViolationException(
                        "Unique constraint violation"
                ));

        assertThrows(
                IllegalStateException.class,
                () -> orchestrationService.syncPayments(MERCHANT_ID)
        );

        verifyNoInteractions(connectionService);
        verifyNoInteractions(paymentClient);
    }

    @Test
    void syncPayments_shouldFailWhenConnectionIsDisconnected() {
        mockJobCreation();

        when(connectionService.getConnection(MERCHANT_ID))
                .thenReturn(connection);

        when(connection.getStatus())
                .thenReturn(RazorpayConnectionStatus.DISCONNECTED);

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, response.status());

        verify(syncJobLifecycleService).markFailed(
                eq(JOB_ID),
                eq(0),
                eq(0),
                eq(0),
                anyString(),
                any(Instant.class)
        );

        verifyNoInteractions(tokenStorageService);
        verifyNoInteractions(paymentClient);
    }

    @Test
    void syncPayments_shouldFailWhenAccessTokenReferenceIsMissing() {
        mockJobCreation();

        when(connectionService.getConnection(MERCHANT_ID))
                .thenReturn(connection);

        when(connection.getStatus())
                .thenReturn(RazorpayConnectionStatus.CONNECTED);

        when(connection.getTokenExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(connection.getAccessTokenReference())
                .thenReturn(null);

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, response.status());

        verify(syncJobLifecycleService).markFailed(
                eq(JOB_ID),
                eq(0),
                eq(0),
                eq(0),
                anyString(),
                any(Instant.class)
        );

        verifyNoInteractions(tokenStorageService);
        verifyNoInteractions(paymentClient);
    }

    @Test
    void syncPayments_shouldPreserveCheckpointWhenLaterPageFails() {
        Instant previousCheckpoint =
                Instant.parse("2026-11-10T10:00:00Z");

        mockJobCreation();
        mockValidConnection(previousCheckpoint);

        List<com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem>
                fullPage = new ArrayList<>(
                Collections.nCopies(100, null)
        );

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(0)
        )).thenReturn(collection(fullPage));

        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(100)
        )).thenThrow(new RuntimeException("Second page failed"));

        when(persistenceService.persistPage(
                eq(MERCHANT_ID),
                anyList(),
                any(Instant.class)
        )).thenReturn(
                new PaymentSyncPersistenceService.PageResult(0, 0)
        );

        PaymentSyncResponse response =
                orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, response.status());
        assertEquals(100, response.fetched());
        assertEquals(previousCheckpoint, response.lastSyncedAt());

        verify(persistenceService, times(1)).persistPage(
                eq(MERCHANT_ID),
                anyList(),
                any(Instant.class)
        );

        verify(syncJobLifecycleService).markFailed(
                eq(JOB_ID),
                eq(100),
                eq(0),
                eq(0),
                anyString(),
                any(Instant.class)
        );

        verify(syncJobLifecycleService, never()).completePaymentSync(
                anyLong(),
                anyLong(),
                anyInt(),
                anyInt(),
                anyInt(),
                any(Instant.class)
        );
    }

    @Test
    void syncPayments_shouldRetryFailedRunWithoutAdvancingCheckpoint() {
        Instant previousCheckpoint = Instant.parse("2026-11-10T10:00:00Z");
        when(syncJobLifecycleService.createPaymentSyncJob(MERCHANT_ID))
                .thenReturn(JOB_ID, JOB_ID + 1);
        mockValidConnection(previousCheckpoint);
        when(paymentClient.fetchPayments(
                eq(ACCESS_TOKEN), any(Instant.class), any(Instant.class),
                eq(100), eq(0)
        )).thenThrow(new IllegalStateException("Temporary upstream failure"))
                .thenReturn(collection(List.of()));
        when(persistenceService.persistPage(
                eq(MERCHANT_ID), anyList(), any(Instant.class)
        )).thenReturn(new PaymentSyncPersistenceService.PageResult(0, 0));
        when(syncJobLifecycleService.completePaymentSync(
                eq(JOB_ID + 1), eq(MERCHANT_ID), eq(0), eq(0), eq(0),
                any(Instant.class)
        )).thenReturn(connection);

        PaymentSyncResponse failed = orchestrationService.syncPayments(MERCHANT_ID);
        PaymentSyncResponse retried = orchestrationService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.FAILED, failed.status());
        assertEquals(previousCheckpoint, failed.lastSyncedAt());
        assertEquals(SyncJobStatus.COMPLETED, retried.status());
        assertEquals(JOB_ID + 1, retried.syncJobId());
        verify(syncJobLifecycleService).markFailed(
                eq(JOB_ID), eq(0), eq(0), eq(0), anyString(), any(Instant.class)
        );
        verify(paymentClient, times(2)).fetchPayments(
                eq(ACCESS_TOKEN), eq(previousCheckpoint.minusSeconds(300)),
                any(Instant.class), eq(100), eq(0)
        );
    }

    @Test
    void syncPayments_shouldBypassTokenChecksInFixtureMode() {
        PaymentSyncOrchestrationService fixtureService =
                new PaymentSyncOrchestrationService(
                        connectionService,
                        tokenStorageService,
                        paymentClient,
                        persistenceService,
                        syncJobLifecycleService,
                        "fixture"
                );

        mockJobCreation();

        when(connectionService.getConnection(MERCHANT_ID))
                .thenReturn(connection);
        when(connection.getLastSyncedAt())
                .thenReturn(null);
        when(paymentClient.fetchPayments(
                eq("fixture-token"),
                any(Instant.class),
                any(Instant.class),
                eq(100),
                eq(0)
        )).thenReturn(collection(List.of()));
        when(persistenceService.persistPage(
                eq(MERCHANT_ID),
                anyList(),
                any(Instant.class)
        )).thenReturn(
                new PaymentSyncPersistenceService.PageResult(0, 0)
        );
        when(syncJobLifecycleService.completePaymentSync(
                eq(JOB_ID),
                eq(MERCHANT_ID),
                eq(0),
                eq(0),
                eq(0),
                any(Instant.class)
        )).thenReturn(connection);

        PaymentSyncResponse response =
                fixtureService.syncPayments(MERCHANT_ID);

        assertEquals(SyncJobStatus.COMPLETED, response.status());
        verifyNoInteractions(tokenStorageService);
    }
}
