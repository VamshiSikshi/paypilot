package com.paypilot.backend.domain.sync;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.paypilot.backend.domain.razorpay.RazorpayConnection;
import com.paypilot.backend.domain.razorpay.RazorpayConnectionService;
import java.time.Instant;
import java.util.Objects;

@Service
public class SyncJobLifecycleService {

    private final SyncJobRepository syncJobRepository;
    private final MerchantRepository merchantRepository;
    private final RazorpayConnectionService razorpayConnectionService;

    public SyncJobLifecycleService(
            SyncJobRepository syncJobRepository,
            MerchantRepository merchantRepository,
            RazorpayConnectionService razorpayConnectionService
    ) {
        this.syncJobRepository = Objects.requireNonNull(syncJobRepository);
        this.merchantRepository = Objects.requireNonNull(merchantRepository);
        this.razorpayConnectionService = Objects.requireNonNull(razorpayConnectionService);
    }

    @Transactional
    public Long createPaymentSyncJob(Long merchantId) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Merchant not found"));

        SyncJob job = new SyncJob(
                merchant,
                SyncResourceType.PAYMENTS,
                SyncTriggerType.MANUAL
        );

        return syncJobRepository.saveAndFlush(job).getId();
    }

    @Transactional
    public void markRunning(Long jobId, Instant startedAt) {
        SyncJob job = getJob(jobId);
        job.markRunning(startedAt);
    }

    @Transactional
    public void markCompleted(
            Long jobId,
            int processed,
            int created,
            int updated,
            Instant completedAt
    ) {
        SyncJob job = getJob(jobId);
        job.markCompleted(processed, created, updated, completedAt);
    }

    @Transactional
    public void markFailed(
            Long jobId,
            int processed,
            int created,
            int updated,
            String errorMessage,
            Instant completedAt
    ) {
        SyncJob job = getJob(jobId);
        job.markFailed(
                processed,
                created,
                updated,
                errorMessage,
                completedAt
        );
    }

    private SyncJob getJob(Long jobId) {
        return syncJobRepository.findById(jobId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Sync job not found"));
    }

    @Transactional
    public RazorpayConnection completePaymentSync(
            Long jobId,
            Long merchantId,
            int processed,
            int created,
            int updated,
            Instant completedAt
    ) {
        SyncJob job = getJob(jobId);

        if (job.getStatus() != SyncJobStatus.RUNNING
                || job.getResourceType() != SyncResourceType.PAYMENTS
                || !job.getMerchant().getId().equals(merchantId)) {
            throw new IllegalStateException("Invalid payment sync job");
        }

        RazorpayConnection connection =
                razorpayConnectionService.recordSuccessfulSync(
                        merchantId,
                        completedAt
                );

        job.markCompleted(
                processed,
                created,
                updated,
                completedAt
        );

        return connection;
    }
}