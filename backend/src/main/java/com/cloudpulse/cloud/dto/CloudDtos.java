package com.cloudpulse.cloud.dto;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class CloudDtos {

    private CloudDtos() {}

    public record ConnectCloudAccountRequest(
            @NotNull(message = "Cloud provider is required") CloudProvider provider,
            @NotBlank(message = "Account name is required") String accountName,
            @NotBlank(message = "External account/project/subscription ID is required") String externalAccountId,
            String authMode,
            String region,
            String secretReference,
            // AWS live fields
            String awsAccessKeyId,
            String awsSecretAccessKey,
            // Azure live fields
            String azureTenantId,
            String azureClientId,
            String azureClientSecret,
            // GCP live fields
            String gcpServiceAccountJson
    ) {}

    public record CloudAccountSummary(
            Long id,
            CloudProvider provider,
            String accountName,
            String externalAccountId,
            String credentialReference,
            String authMode,
            String status,
            String lastError,
            List<String> regions,
            long resourceCount,
            Instant lastSyncedAt,
            Instant createdAt
    ) {}

    public record CloudHealth(
            CloudProvider provider,
            double healthScore,
            int totalResources,
            int healthyResources,
            int degradedResources,
            String status,
            String dataSource,
            String message
    ) {}

    public record DiscoveredResource(
            String resourceId,
            String name,
            CloudProvider provider,
            String resourceType,
            String category,
            String region,
            String status,
            String instanceSize,
            Double monthlyCostEstimate,
            Double uptimePercent,
            String dataSource,
            Map<String, String> tags
    ) {}

    public record ResourceMetricSnapshot(
            String resourceId,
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

    public record CloudCostSample(
            CloudProvider provider,
            String serviceName,
            String region,
            double amount,
            String currency,
            LocalDate billingDate,
            String dataSource
    ) {}
}
