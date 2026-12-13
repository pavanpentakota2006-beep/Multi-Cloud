package com.cloudpulse.alerts;

import com.cloudpulse.cloud.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findAllByOrderByLastSeenAtDesc();
    List<Alert> findByProviderOrderByLastSeenAtDesc(CloudProvider provider);
    Optional<Alert> findFirstByDedupKeyAndStatusIn(String dedupKey, Collection<String> statuses);
    long countByStatusIn(Collection<String> statuses);
}
