package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudAccount;
import com.cloudpulse.cloud.CloudAccountRepository;
import com.cloudpulse.cloud.CloudAdapter;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.cloud.CloudService;
import com.cloudpulse.cloud.dto.CloudDtos.ResourceMetricSnapshot;
import com.cloudpulse.monitoring.dto.MonitoringDtos.*;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class MetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(MetricsCollector.class);

    private final CloudAccountRepository accountRepository;
    private final CloudResourceRepository resourceRepository;
    private final CloudService cloudService;
    private final MetricsProcessor metricsProcessor;
    private final SimpMessagingTemplate messagingTemplate;
    private final boolean demoMode;

    private final AtomicInteger totalResourcesGauge = new AtomicInteger(0);
    private final Map<CloudProvider, AtomicInteger> providerCpuAvgGauge = new ConcurrentHashMap<>();

    public MetricsCollector(
            CloudAccountRepository accountRepository,
            CloudResourceRepository resourceRepository,
            CloudService cloudService,
            MetricsProcessor metricsProcessor,
            SimpMessagingTemplate messagingTemplate,
            MeterRegistry meterRegistry,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.accountRepository = accountRepository;
        this.resourceRepository = resourceRepository;
        this.cloudService = cloudService;
        this.metricsProcessor = metricsProcessor;
        this.messagingTemplate = messagingTemplate;
        this.demoMode = demoMode;

        Gauge.builder("cloudpulse.resources.total", totalResourcesGauge, AtomicInteger::get)
                .description("Total discovered multi-cloud resources")
                .register(meterRegistry);

        for (CloudProvider p : CloudProvider.values()) {
            AtomicInteger cpuVal = new AtomicInteger(0);
            providerCpuAvgGauge.put(p, cpuVal);
            Gauge.builder("cloudpulse.provider.cpu.avg", cpuVal, AtomicInteger::get)
                    .tag("provider", p.name())
                    .description("Latest average CPU utilization per cloud provider")
                    .register(meterRegistry);
        }
    }

    public List<MetricPoint> collectAllAndBroadcast() {
        List<CloudAccount> accounts = accountRepository.findAll();
        Map<Long, CloudAccount> accountById = new HashMap<>();
        accounts.forEach(a -> accountById.put(a.getId(), a));

        List<CloudResource> resources = resourceRepository.findAll();
        totalResourcesGauge.set(resources.size());

        List<MetricPoint> collectedPoints = new ArrayList<>();
        Map<CloudProvider, List<Double>> cpuByProvider = new EnumMap<>(CloudProvider.class);

        for (CloudResource resource : resources) {
            CloudAccount account = accountById.get(resource.getAccountId());
            if (account == null || "DISCONNECTED".equalsIgnoreCase(account.getStatus())) {
                continue;
            }
            try {
                CloudAdapter adapter = cloudService.getAdapter(resource.getProvider());
                ResourceMetricSnapshot snapshot = adapter.fetchMetrics(account, resource.getResourceId());
                metricsProcessor.processAndStore(resource, snapshot);

                if (snapshot.cpuUsage() != null) {
                    cpuByProvider.computeIfAbsent(resource.getProvider(), k -> new ArrayList<>())
                            .add(snapshot.cpuUsage());
                }

                collectedPoints.add(new MetricPoint(
                        resource.getResourceId(),
                        resource.getName(),
                        resource.getProvider(),
                        snapshot.cpuUsage(),
                        snapshot.memoryUsage(),
                        snapshot.diskUsage(),
                        snapshot.networkInMbps(),
                        snapshot.networkOutMbps(),
                        snapshot.latencyMs(),
                        snapshot.availabilityPercent(),
                        snapshot.dataSource(),
                        snapshot.recordedAt()
                ));
            } catch (Exception ex) {
                log.warn("Isolated telemetry collection failure for {} ({}): {}",
                        resource.getResourceId(), resource.getProvider(), ex.getMessage());
            }
        }

        cpuByProvider.forEach((provider, values) -> {
            if (!values.isEmpty()) {
                int avg = (int) Math.round(values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
                providerCpuAvgGauge.get(provider).set(avg);
            }
        });

        InfrastructureHealthSummary health = computeHealthSummary(resources, collectedPoints);
        try {
            messagingTemplate.convertAndSend("/topic/metrics",
                    new LiveTelemetryPayload("TELEMETRY_UPDATE", Instant.now(), collectedPoints, health));
        } catch (Exception ex) {
            log.debug("WebSocket broadcast skipped: {}", ex.getMessage());
        }

        return collectedPoints;
    }

    private InfrastructureHealthSummary computeHealthSummary(
            List<CloudResource> resources,
            List<MetricPoint> points
    ) {
        int healthy = (int) resources.stream().filter(r -> "HEALTHY".equalsIgnoreCase(r.getStatus())).count();
        int warning = (int) resources.stream().filter(r -> "WARNING".equalsIgnoreCase(r.getStatus())).count();
        int critical = (int) resources.stream().filter(r -> "CRITICAL".equalsIgnoreCase(r.getStatus())).count();
        long providers = resources.stream().map(CloudResource::getProvider).distinct().count();

        return new InfrastructureHealthSummary(
                averageNullable(points.stream().map(MetricPoint::cpuUsage).toList()),
                averageNullable(points.stream().map(MetricPoint::memoryUsage).toList()),
                averageNullable(points.stream().map(MetricPoint::diskUsage).toList()),
                averageNullable(resources.stream().map(CloudResource::getUptimePercent).toList()),
                resources.size(),
                healthy,
                warning,
                critical,
                (int) providers,
                demoMode,
                Instant.now()
        );
    }

    private Double averageNullable(List<Double> values) {
        List<Double> nonNull = values.stream().filter(Objects::nonNull).toList();
        if (nonNull.isEmpty()) {
            return null;
        }
        double avg = nonNull.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        return Math.round(avg * 100.0) / 100.0;
    }
}
