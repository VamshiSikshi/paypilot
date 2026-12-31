package com.paypilot.backend.domain.sync;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SyncJobRepository extends JpaRepository<SyncJob, Long> {

    List<SyncJob> findByMerchantIdOrderByCreatedAtDesc(Long merchantId);

    long countByMerchantIdAndStatus(Long merchantId, SyncJobStatus status);

    Optional<SyncJob> findFirstByMerchantIdAndResourceTypeAndStatusIn(
            Long merchantId,
            SyncResourceType resourceType,
            Collection<SyncJobStatus> statuses
    );
}
