CREATE UNIQUE INDEX uq_sync_jobs_active_payment_sync
    ON sync_jobs (merchant_id)
    WHERE resource_type = 'PAYMENTS'
      AND status IN ('PENDING', 'RUNNING');