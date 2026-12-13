package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.monitoring.dto.MonitoringDtos.MetricPoint;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MissingMetricsHandlingTest {

    @Test
    void missingMetricsRemainNullAndAreNeverDisplayedAsZero() {
        MetricsRepository metricsRepo = mock(MetricsRepository.class);
        CloudResourceRepository resourceRepo = mock(CloudResourceRepository.class);

        CloudResource bucket = new CloudResource();
        bucket.setResourceId("s3-archive");
        bucket.setName("archive-bucket");
        bucket.setProvider(CloudProvider.AWS);
        bucket.setCategory("STORAGE");
        bucket.setUptimePercent(100.0);
        bucket.setDataSource("DEMO_SIMULATED");

        ResourceMetric metric = new ResourceMetric();
        metric.setResourceId("s3-archive");
        metric.setProvider(CloudProvider.AWS);
        metric.setCpuUsage(null);
        metric.setMemoryUsage(null);
        metric.setDiskUsage(58.4);
        metric.setRecordedAt(Instant.now());

        when(resourceRepo.findAll()).thenReturn(List.of(bucket));
        when(metricsRepo.findTopByResourceIdOrderByRecordedAtDesc("s3-archive"))
                .thenReturn(Optional.of(metric));

        MonitoringService service = new MonitoringService(metricsRepo, resourceRepo, true);
        List<MetricPoint> latest = service.getLatestMetrics(CloudProvider.AWS, "s3-archive");

        assertThat(latest).hasSize(1);
        assertThat(latest.get(0).cpuUsage()).isNull();
        assertThat(latest.get(0).memoryUsage()).isNull();
        assertThat(latest.get(0).diskUsage()).isEqualTo(58.4);
        assertThat(service.getInfrastructureHealth(CloudProvider.AWS).cpuUsage()).isNull();
    }
}
