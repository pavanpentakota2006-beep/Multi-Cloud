package com.cloudpulse.monitoring.dto;

import com.cloudpulse.cloud.CloudProvider;
import java.time.Instant;
import java.util.List;

public final class MonitoringDtos {

    private MonitoringDtos() {}

    public record MetricPoint(
            String resourceId,
            String resourceName,
            CloudProvider provider,
            Double cpuUsage,
            Double memoryUsage,
            Double diskUsage,
            Double networkInMbps,
            Double networkOutMbps,
            Double latencyMs,
            Double availabilityPercent,
            String dataSource,
            Instant recordedAt
    ) {}

    public record TimeSeriesBucket(
            Instant timestamp,
            Double avgCpu,
            Double avgMemory,
            Double avgDisk,
            Double avgNetworkMbps,
            Double avgLatencyMs,
            Double awsCpu,
            Double azureCpu,
            Double gcpCpu
    ) {}

    public record InfrastructureHealthSummary(
            Double cpuUsage,
            Double memoryUsage,
            Double diskUsage,
            Double availability,
            int totalResources,
            int healthyResources,
            int warningResources,
            int criticalResources,
            int connectedProviders,
            boolean demoMode,
            Instant evaluatedAt
    ) {}

    public record SlaReportItem(
            String resourceId,
            String resourceName,
            CloudProvider provider,
            String resourceType,
            Double uptimePercent,
            double slaTargetPercent,
            double downtimeMinutes30d,
            String complianceStatus
    ) {}

    public record LiveTelemetryPayload(
            String type,
            Instant timestamp,
            List<MetricPoint> latestMetrics,
            InfrastructureHealthSummary health
    ) {}
}
