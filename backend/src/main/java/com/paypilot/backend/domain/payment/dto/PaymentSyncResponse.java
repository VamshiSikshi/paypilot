package com.paypilot.backend.domain.payment.dto;

import com.paypilot.backend.domain.sync.SyncJobStatus;

import java.time.Instant;

public record PaymentSyncResponse(
        Long syncJobId,
        SyncJobStatus status,
        int fetched,
        int created,
        int updated,
        Instant startedAt,
        Instant completedAt,
        Instant lastSyncedAt,
        String message
) {}