package com.cloudpulse.cloud;

import com.cloudpulse.cloud.dto.CloudDtos.*;
import java.util.List;

/**
 * Unified abstraction layer for multi-cloud discovery, telemetry, health, and billing.
 * Implementations isolate provider-specific SDK logic (AWS, Azure, GCP) behind a single contract.
 */
public interface CloudAdapter {

    CloudProvider getProvider();

    List<DiscoveredResource> discoverResources();

    ResourceMetricSnapshot fetchMetrics(String resourceId);

    CloudHealth getHealth();

    List<CloudCostSample> fetchCosts();

    /**
     * Validates provider credentials safely before persisting a cloud account connection.
     */
    void validateCredentials(ConnectCloudAccountRequest request);

    default List<DiscoveredResource> discoverResources(CloudAccount account) {
        return discoverResources();
    }

    default ResourceMetricSnapshot fetchMetrics(CloudAccount account, String resourceId) {
        return fetchMetrics(resourceId);
    }

    default CloudHealth getHealth(CloudAccount account) {
        return getHealth();
    }

    default List<CloudCostSample> fetchCosts(CloudAccount account) {
        return fetchCosts();
    }
}
