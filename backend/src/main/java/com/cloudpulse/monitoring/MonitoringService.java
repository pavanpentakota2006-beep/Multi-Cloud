package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.monitoring.dto.MonitoringDtos.*;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MonitoringService {

    private final MetricsRepository metricsRepository;
    private final CloudResourceRepository resourceRepository;
    private final boolean demoMode;

    public MonitoringService(
            MetricsRepository metricsRepository,
            CloudResourceRepository resourceRepository,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.metricsRepository = metricsRepository;
        this.resourceRepository = resourceRepository;
        this.demoMode = demoMode;
    }

    @Transactional(readOnly = true)
    public List<MetricPoint> getLatestMetrics(CloudProvider provider, String resourceId) {
        List<CloudResource> resources = resourceRepository.findAll().stream()
                .filter(r -> provider == null || r.getProvider() == provider)
                .filter(r -> resourceId == null || resourceId.isBlank() || r.getResourceId().equals(resourceId))
                .toList();

        List<MetricPoint> latest = new ArrayList<>();
        for (CloudResource r : resources) {
            Optional<ResourceMetric> opt = metricsRepository.findTopByResourceIdOrderByRecordedAtDesc(r.getResourceId());
            if (opt.isPresent()) {
                ResourceMetric m = opt.get();
                latest.add(new MetricPoint(
                        r.getResourceId(),
                        r.getName(),
                        r.getProvider(),
                        m.getCpuUsage(),
                        m.getMemoryUsage(),
                        m.getDiskUsage(),
                        m.getNetworkInMbps(),
                        m.getNetworkOutMbps(),
                        m.getLatencyMs(),
                        m.getAvailabilityPercent(),
                        m.getDataSource(),
                        m.getRecordedAt()
                ));
            } else {
                // Missing metrics stay null, NEVER fabricated as zero
                latest.add(new MetricPoint(
                        r.getResourceId(),
                        r.getName(),
                        r.getProvider(),
                        null, null, null, null, null, null,
                        r.getUptimePercent(),
                        r.getDataSource(),
                        r.getLastSeenAt()
                ));
            }
        }
        return latest;
    }

    @Transactional(readOnly = true)
    public List<TimeSeriesBucket> getTimeSeries(CloudProvider provider, String resourceId, int hours) {
        int clampedHours = Math.max(1, Math.min(hours, 168));
        Instant since = Instant.now().minus(clampedHours, ChronoUnit.HOURS);

        List<ResourceMetric> raw;
        if (resourceId != null && !resourceId.isBlank()) {
            raw = metricsRepository.findByResourceIdAndRecordedAtAfterOrderByRecordedAtAsc(resourceId, since);
        } else if (provider != null) {
            raw = metricsRepository.findByProviderAndRecordedAtAfterOrderByRecordedAtAsc(provider, since);
        } else {
            raw = metricsRepository.findByRecordedAtAfterOrderByRecordedAtAsc(since);
        }

        if (raw.isEmpty()) {
            return List.of();
        }

        long bucketSeconds = clampedHours <= 2 ? 60L : (clampedHours <= 24 ? 900L : 3600L);
        Map<Long, List<ResourceMetric>> grouped = raw.stream()
                .collect(Collectors.groupingBy(m -> m.getRecordedAt().getEpochSecond() / bucketSeconds,
                        TreeMap::new, Collectors.toList()));

        List<TimeSeriesBucket> buckets = new ArrayList<>();
        for (Map.Entry<Long, List<ResourceMetric>> entry : grouped.entrySet()) {
            List<ResourceMetric> items = entry.getValue();
            Instant ts = Instant.ofEpochSecond(entry.getKey() * bucketSeconds);

            buckets.add(new TimeSeriesBucket(
                    ts,
                    avg(items.stream().map(ResourceMetric::getCpuUsage).toList()),
                    avg(items.stream().map(ResourceMetric::getMemoryUsage).toList()),
                    avg(items.stream().map(ResourceMetric::getDiskUsage).toList()),
                    avg(items.stream().map(ResourceMetric::getNetworkInMbps).toList()),
                    avg(items.stream().map(ResourceMetric::getLatencyMs).toList()),
                    avg(items.stream().filter(m -> m.getProvider() == CloudProvider.AWS).map(ResourceMetric::getCpuUsage).toList()),
                    avg(items.stream().filter(m -> m.getProvider() == CloudProvider.AZURE).map(ResourceMetric::getCpuUsage).toList()),
                    avg(items.stream().filter(m -> m.getProvider() == CloudProvider.GCP).map(ResourceMetric::getCpuUsage).toList())
            ));
        }
        return buckets;
    }

    @Transactional(readOnly = true)
    public InfrastructureHealthSummary getInfrastructureHealth(CloudProvider provider) {
        List<CloudResource> resources = provider != null
                ? resourceRepository.findByProviderOrderByNameAsc(provider)
                : resourceRepository.findAll();
        List<MetricPoint> latest = getLatestMetrics(provider, null);

        int healthy = (int) resources.stream().filter(r -> "HEALTHY".equalsIgnoreCase(r.getStatus())).count();
        int warning = (int) resources.stream().filter(r -> "WARNING".equalsIgnoreCase(r.getStatus())).count();
        int critical = (int) resources.stream().filter(r -> "CRITICAL".equalsIgnoreCase(r.getStatus())).count();
        long providers = resources.stream().map(CloudResource::getProvider).distinct().count();

        return new InfrastructureHealthSummary(
                avg(latest.stream().map(MetricPoint::cpuUsage).toList()),
                avg(latest.stream().map(MetricPoint::memoryUsage).toList()),
                avg(latest.stream().map(MetricPoint::diskUsage).toList()),
                avg(resources.stream().map(CloudResource::getUptimePercent).toList()),
                resources.size(),
                healthy,
                warning,
                critical,
                (int) providers,
                demoMode,
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public List<SlaReportItem> getSlaReport(CloudProvider provider) {
        double slaTarget = 99.90;
        double minutesIn30d = 30.0 * 24.0 * 60.0;
        List<CloudResource> resources = provider != null
                ? resourceRepository.findByProviderOrderByNameAsc(provider)
                : resourceRepository.findAll();

        return resources.stream().map(r -> {
            Double uptime = r.getUptimePercent();
            double downtime = uptime != null ? Math.round(((100.0 - uptime) / 100.0 * minutesIn30d) * 10.0) / 10.0 : 0.0;
            String status;
            if (uptime == null) {
                status = "UNKNOWN";
            } else if (uptime >= slaTarget) {
                status = "COMPLIANT";
            } else if (uptime >= 99.5) {
                status = "AT_RISK";
            } else {
                status = "BREACHED";
            }
            return new SlaReportItem(
                    r.getResourceId(), r.getName(), r.getProvider(), r.getResourceType(),
                    uptime, slaTarget, downtime, status
            );
        }).toList();
    }

    private Double avg(List<Double> values) {
        List<Double> valid = values.stream().filter(Objects::nonNull).toList();
        if (valid.isEmpty()) {
            return null;
        }
        double mean = valid.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        return Math.round(mean * 100.0) / 100.0;
    }
}
