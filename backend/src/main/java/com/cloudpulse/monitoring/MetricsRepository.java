package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MetricsRepository extends JpaRepository<ResourceMetric, Long> {
    List<ResourceMetric> findByResourceIdAndRecordedAtAfterOrderByRecordedAtAsc(String resourceId, Instant since);
    List<ResourceMetric> findByProviderAndRecordedAtAfterOrderByRecordedAtAsc(CloudProvider provider, Instant since);
    List<ResourceMetric> findByRecordedAtAfterOrderByRecordedAtAsc(Instant since);
    Optional<ResourceMetric> findTopByResourceIdOrderByRecordedAtDesc(String resourceId);
}
