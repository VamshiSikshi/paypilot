package com.paypilot.backend.domain.sync;

import com.paypilot.backend.domain.merchant.Merchant;
import jakarta.persistence.*;
import java.util.Objects;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

@Entity
@Table(name = "sync_jobs")
public class SyncJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "merchant_id", nullable = false)
    private Merchant merchant;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 30)
    private SyncResourceType resourceType;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "records_processed", nullable = false)
    private Integer recordsProcessed;

    @Column(name = "records_created", nullable = false)
    private Integer recordsCreated;

    @Column(name = "records_updated", nullable = false)
    private Integer recordsUpdated;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SyncJobStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 30)
    private SyncTriggerType triggerType;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    protected SyncJob() {
    }

    public SyncJob(
            Merchant merchant,
            SyncResourceType resourceType,
            SyncTriggerType triggerType
    ) {
        this.merchant = merchant;
        this.resourceType = resourceType;
        this.status = SyncJobStatus.PENDING;
        this.triggerType = triggerType;
        this.recordsProcessed = 0;
        this.recordsCreated = 0;
        this.recordsUpdated = 0;

        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Merchant getMerchant() {
        return merchant;
    }

    public SyncResourceType getResourceType() {
        return resourceType;
    }

    public SyncJobStatus getStatus() {
        return status;
    }

    public SyncTriggerType getTriggerType() {
        return triggerType;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Integer getRecordsProcessed() {
        return recordsProcessed;
    }

    public Integer getRecordsCreated() {
        return recordsCreated;
    }

    public Integer getRecordsUpdated() {
        return recordsUpdated;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markRunning(Instant startedAt) {
        Objects.requireNonNull(startedAt, "Started time is required");

        if (status != SyncJobStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending jobs can start"
            );
        }

        this.status = SyncJobStatus.RUNNING;
        this.startedAt = startedAt;
        this.updatedAt = startedAt;
    }

    public void markCompleted(
            int recordsProcessed,
            int recordsCreated,
            int recordsUpdated,
            Instant completedAt
    ) {
        validateCounts(recordsProcessed, recordsCreated, recordsUpdated);
        Objects.requireNonNull(completedAt, "Completion time is required");

        if (status != SyncJobStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only running jobs can complete"
            );
        }

        this.recordsProcessed = recordsProcessed;
        this.recordsCreated = recordsCreated;
        this.recordsUpdated = recordsUpdated;
        this.status = SyncJobStatus.COMPLETED;
        this.completedAt = completedAt;
        this.errorMessage = null;
        this.updatedAt = completedAt;
    }

    public void markFailed(
            int recordsProcessed,
            int recordsCreated,
            int recordsUpdated,
            String errorMessage,
            Instant completedAt
    ) {
        validateCounts(recordsProcessed, recordsCreated, recordsUpdated);
        Objects.requireNonNull(completedAt, "Completion time is required");

        if (status != SyncJobStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only running jobs can fail"
            );
        }

        this.recordsProcessed = recordsProcessed;
        this.recordsCreated = recordsCreated;
        this.recordsUpdated = recordsUpdated;
        this.status = SyncJobStatus.FAILED;
        this.errorMessage = sanitizeErrorMessage(errorMessage);
        this.completedAt = completedAt;
        this.updatedAt = completedAt;
    }

    private void validateCounts(
            int processed,
            int created,
            int updated
    ) {
        if (processed < 0 || created < 0 || updated < 0) {
            throw new IllegalArgumentException(
                    "Record counts cannot be negative"
            );
        }

        if (created + (long) updated > processed) {
            throw new IllegalArgumentException(
                    "Created and updated counts cannot exceed processed records"
            );
        }
    }

    private String sanitizeErrorMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Payment synchronization failed";
        }

        return message.length() <= 1000
                ? message
                : message.substring(0, 1000);
    }
}