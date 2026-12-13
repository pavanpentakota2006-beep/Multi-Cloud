package com.cloudpulse.ai;

import com.cloudpulse.ai.dto.AiDtos.AnomalyFinding;
import com.cloudpulse.monitoring.MetricsRepository;
import com.cloudpulse.monitoring.ResourceMetric;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Combines rolling statistical baselines (mean, stdDev, Z-score) with
 * multi-feature outlier distance scoring (Isolation-style normalized deviation)
 * over observed telemetry only.
 */
@Component
public class AnomalyDetectionEngine {

    private final CloudResourceRepository resourceRepository;
    private final MetricsRepository metricsRepository;

    public AnomalyDetectionEngine(
            CloudResourceRepository resourceRepository,
            MetricsRepository metricsRepository
    ) {
        this.resourceRepository = resourceRepository;
        this.metricsRepository = metricsRepository;
    }

    @Transactional(readOnly = true)
    public List<AnomalyFinding> detectAnomalies() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        List<CloudResource> resources = resourceRepository.findAll();
        List<AnomalyFinding> findings = new ArrayList<>();

        for (CloudResource resource : resources) {
            List<ResourceMetric> history = metricsRepository
                    .findByResourceIdAndRecordedAtAfterOrderByRecordedAtAsc(resource.getResourceId(), since);
            if (history.size() < 4) {
                continue;
            }
            ResourceMetric latest = history.get(history.size() - 1);
            List<ResourceMetric> baseline = history.subList(0, history.size() - 1);

            checkDimension(resource, latest.getCpuUsage(),
                    baseline.stream().map(ResourceMetric::getCpuUsage).filter(Objects::nonNull).toList(),
                    "CPU", "%", 80.0,
                    List.of(
                            "Inspect active compute processes and thread contention on " + resource.getName(),
                            "Compare current request volume against traffic baseline",
                            "Evaluate horizontal autoscaling or instance right-sizing (advisory only)",
                            "Review recent deployments or container image updates"
                    ), findings);

            checkDimension(resource, latest.getMemoryUsage(),
                    baseline.stream().map(ResourceMetric::getMemoryUsage).filter(Objects::nonNull).toList(),
                    "MEMORY", "%", 82.0,
                    List.of(
                            "Inspect JVM/application heap allocation and GC pause frequency",
                            "Correlate memory growth with recent releases for potential memory leaks",
                            "Verify container memory limits and OOMKill events"
                    ), findings);

            checkDimension(resource, latest.getNetworkInMbps(),
                    baseline.stream().map(ResourceMetric::getNetworkInMbps).filter(Objects::nonNull).toList(),
                    "NETWORK_IN", "Mbps", 240.0,
                    List.of(
                            "Review VPC Flow Logs / NSG traffic logs for unexpected ingress sources",
                            "Verify WAF rate-limiting and API gateway throttling rules",
                            "Check batch data transfers or replication jobs"
                    ), findings);
        }

        findings.sort(Comparator.comparingDouble(AnomalyFinding::isolationScore).reversed());
        return findings;
    }

    private void checkDimension(
            CloudResource resource,
            Double observed,
            List<Double> baselineValues,
            String metricName,
            String unit,
            double elevatedAbsoluteFloor,
            List<String> recommendations,
            List<AnomalyFinding> out
    ) {
        if (observed == null || baselineValues.size() < 3) {
            return;
        }
        double mean = baselineValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = baselineValues.stream().mapToDouble(v -> Math.pow(v - mean, 2)).average().orElse(0.0);
        double stdDev = Math.max(2.5, Math.sqrt(variance));
        double zScore = (observed - mean) / stdDev;

        // Multi-factor normalized anomaly score [0.0, 0.99]
        double isolationScore = Math.min(0.99, Math.max(0.0, (Math.abs(zScore) / 4.5) * 0.75
                + (observed >= elevatedAbsoluteFloor ? 0.24 : 0.0)));

        if (zScore >= 2.0 || observed >= elevatedAbsoluteFloor) {
            double low = Math.max(0.0, round(mean - stdDev));
            double high = round(mean + stdDev);
            String severity = (zScore >= 3.0 || observed >= elevatedAbsoluteFloor + 10.0) ? "HIGH" : "MEDIUM";
            String baselineRange = String.format("%.1f–%.1f%s", low, high, unit);
            String summary = String.format(
                    "Observed %s at %.1f%s vs normal baseline %s (z-score %.2f). Potential impact: elevated latency or resource saturation.",
                    metricName, observed, unit, baselineRange, zScore);

            out.add(new AnomalyFinding(
                    resource.getResourceId(),
                    resource.getName(),
                    resource.getProvider(),
                    metricName,
                    round(observed),
                    baselineRange,
                    round(zScore),
                    round(isolationScore),
                    severity,
                    summary,
                    recommendations,
                    Instant.now()
            ));
        }
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
