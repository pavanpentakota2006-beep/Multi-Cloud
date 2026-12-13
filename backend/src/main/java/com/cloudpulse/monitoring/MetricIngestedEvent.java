package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;

public record MetricIngestedEvent(
        Long resourceRefId,
        String resourceId,
        String resourceName,
        CloudProvider provider,
        Double cpuUsage,
        Double memoryUsage,
        Double diskUsage,
        Double networkInMbps,
        Double latencyMs
) {}
