package com.cloudpulse.cloud.gcp;

import com.cloudpulse.cloud.*;
import com.cloudpulse.cloud.dto.CloudDtos.*;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.CloudIntegrationException;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.compute.v1.Instance;
import com.google.cloud.compute.v1.InstancesClient;
import com.google.cloud.compute.v1.InstancesScopedList;
import com.google.cloud.compute.v1.InstancesSettings;
import com.google.cloud.monitoring.v3.MetricServiceClient;
import com.google.cloud.monitoring.v3.MetricServiceSettings;
import com.google.cloud.storage.Bucket;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.monitoring.v3.ListTimeSeriesRequest;
import com.google.monitoring.v3.Point;
import com.google.monitoring.v3.ProjectName;
import com.google.monitoring.v3.TimeInterval;
import com.google.monitoring.v3.TimeSeries;
import com.google.protobuf.Timestamp;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class GcpCloudAdapter implements CloudAdapter {

    private final EncryptionService encryptionService;
    private final CloudRetryExecutor retryExecutor;
    private final ObjectMapper objectMapper;

    public GcpCloudAdapter(
            EncryptionService encryptionService,
            CloudRetryExecutor retryExecutor,
            ObjectMapper objectMapper
    ) {
        this.encryptionService = encryptionService;
        this.retryExecutor = retryExecutor;
        this.objectMapper = objectMapper;
    }

    @Override
    public CloudProvider getProvider() {
        return CloudProvider.GCP;
    }

    @Override
    public void validateCredentials(ConnectCloudAccountRequest request) {
        if (!"LIVE_API".equalsIgnoreCase(request.authMode())) {
            return;
        }
        String saJson = request.gcpServiceAccountJson();
        if (saJson == null || saJson.isBlank()) {
            throw new BadRequestException("GCP live mode requires Service Account JSON credentials");
        }
        try {
            ServiceAccountCredentials credentials = ServiceAccountCredentials.fromStream(
                    new ByteArrayInputStream(saJson.getBytes(StandardCharsets.UTF_8)));
            retryExecutor.executeWithRetry("gcp-oauth-refresh", 2, 300L, () -> {
                try {
                    credentials.refreshIfExpired();
                    return credentials.getAccessToken();
                } catch (Exception e) {
                    throw new CloudIntegrationException("OAuth token refresh failed: " + e.getMessage(), e);
                }
            });
        } catch (CloudIntegrationException ex) {
            throw new BadRequestException("GCP Service Account validation failed: " + ex.getMessage());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid GCP Service Account JSON: " + ex.getMessage());
        }
    }

    @Override
    public List<DiscoveredResource> discoverResources() {
        return demoResources();
    }

    @Override
    public List<DiscoveredResource> discoverResources(CloudAccount account) {
        if (!"LIVE_API".equalsIgnoreCase(account.getAuthMode())) {
            return demoResources();
        }
        ServiceAccountCredentials credentials = extractCredentials(account);
        String projectId = account.getExternalAccountId();

        return retryExecutor.executeWithRetry("gcp-discover-resources", 3, 400L, () -> {
            List<DiscoveredResource> list = new ArrayList<>();

            // 1. Discover Compute Engine VMs across all zones
            try (InstancesClient instancesClient = InstancesClient.create(
                    InstancesSettings.newBuilder()
                            .setCredentialsProvider(FixedCredentialsProvider.create(credentials))
                            .build())) {
                for (Map.Entry<String, InstancesScopedList> entry : instancesClient.aggregatedList(projectId).iterateAll()) {
                    InstancesScopedList scoped = entry.getValue();
                    if (scoped == null || scoped.getInstancesList() == null) {
                        continue;
                    }
                    String zone = entry.getKey().replace("zones/", "");
                    for (Instance inst : scoped.getInstancesList()) {
                        String rawStatus = inst.getStatus();
                        String mappedStatus = "RUNNING".equalsIgnoreCase(rawStatus) ? "HEALTHY"
                                : ("TERMINATED".equalsIgnoreCase(rawStatus) ? "STOPPED" : "WARNING");
                        String machineType = inst.getMachineType();
                        String shortMachine = machineType.contains("/")
                                ? machineType.substring(machineType.lastIndexOf('/') + 1)
                                : machineType;

                        list.add(new DiscoveredResource(
                                String.valueOf(inst.getId()),
                                inst.getName(),
                                CloudProvider.GCP,
                                "Compute Engine",
                                "COMPUTE",
                                zone,
                                mappedStatus,
                                shortMachine,
                                null,
                                "HEALTHY".equals(mappedStatus) ? 99.98 : null,
                                "LIVE_GCP_API",
                                Map.of("project", projectId, "zone", zone)
                        ));
                    }
                }
            } catch (Exception ex) {
                throw new CloudIntegrationException("Failed to list GCP Compute Engine instances: " + ex.getMessage(), ex);
            }

            // 2. Discover Cloud Storage Buckets
            Storage storage = StorageOptions.newBuilder()
                    .setProjectId(projectId)
                    .setCredentials(credentials)
                    .build()
                    .getService();
            for (Bucket bucket : storage.list().iterateAll()) {
                list.add(new DiscoveredResource(
                        "gs://" + bucket.getName(),
                        bucket.getName(),
                        CloudProvider.GCP,
                        "Cloud Storage",
                        "STORAGE",
                        bucket.getLocation(),
                        "HEALTHY",
                        bucket.getStorageClass() != null ? bucket.getStorageClass().toString() : "STANDARD",
                        null,
                        99.99,
                        "LIVE_GCP_API",
                        Map.of("project", projectId)
                ));
            }
            return list;
        });
    }

    @Override
    public ResourceMetricSnapshot fetchMetrics(String resourceId) {
        return demoMetricSnapshot(resourceId);
    }

    @Override
    public ResourceMetricSnapshot fetchMetrics(CloudAccount account, String resourceId) {
        if (!"LIVE_API".equalsIgnoreCase(account.getAuthMode())) {
            return demoMetricSnapshot(resourceId);
        }
        if (resourceId.startsWith("gs://")) {
            return new ResourceMetricSnapshot(
                    resourceId, CloudProvider.GCP, null, null, null, null, null, null, 99.99,
                    "LIVE_GCP_API", Instant.now());
        }

        ServiceAccountCredentials credentials = extractCredentials(account);
        String projectId = account.getExternalAccountId();

        return retryExecutor.executeWithRetry("gcp-monitoring-metrics", 2, 350L, () -> {
            try (MetricServiceClient client = MetricServiceClient.create(
                    MetricServiceSettings.newBuilder()
                            .setCredentialsProvider(FixedCredentialsProvider.create(credentials))
                            .build())) {
                Instant end = Instant.now();
                Instant start = end.minus(15, ChronoUnit.MINUTES);
                TimeInterval interval = TimeInterval.newBuilder()
                        .setStartTime(Timestamp.newBuilder().setSeconds(start.getEpochSecond()).build())
                        .setEndTime(Timestamp.newBuilder().setSeconds(end.getEpochSecond()).build())
                        .build();

                Double cpuRatio = queryLatestGcpMetric(client, projectId,
                        "metric.type=\"compute.googleapis.com/instance/cpu/utilization\" AND resource.labels.instance_id=\"" + resourceId + "\"",
                        interval);
                Double netInBytes = queryLatestGcpMetric(client, projectId,
                        "metric.type=\"compute.googleapis.com/instance/network/received_bytes_count\" AND resource.labels.instance_id=\"" + resourceId + "\"",
                        interval);
                Double netOutBytes = queryLatestGcpMetric(client, projectId,
                        "metric.type=\"compute.googleapis.com/instance/network/sent_bytes_count\" AND resource.labels.instance_id=\"" + resourceId + "\"",
                        interval);

                Double cpuPercent = cpuRatio != null ? round(cpuRatio * 100.0) : null;
                Double netInMbps = netInBytes != null ? round(netInBytes / (60.0 * 125_000.0)) : null;
                Double netOutMbps = netOutBytes != null ? round(netOutBytes / (60.0 * 125_000.0)) : null;

                return new ResourceMetricSnapshot(
                        resourceId,
                        CloudProvider.GCP,
                        cpuPercent,
                        null, // Memory requires Ops Agent on GCE; keep null if uninstrumented
                        null,
                        netInMbps,
                        netOutMbps,
                        null,
                        cpuPercent != null ? 99.98 : null,
                        "LIVE_GCP_API",
                        Instant.now()
                );
            } catch (Exception ex) {
                throw new CloudIntegrationException("Failed to query GCP Cloud Monitoring: " + ex.getMessage(), ex);
            }
        });
    }

    @Override
    public CloudHealth getHealth() {
        return new CloudHealth(CloudProvider.GCP, 99.0, 5, 5, 0, "HEALTHY", "DEMO_SIMULATED",
                "Simulated GCP telemetry preview");
    }

    @Override
    public CloudHealth getHealth(CloudAccount account) {
        if (!"LIVE_API".equalsIgnoreCase(account.getAuthMode())) {
            return getHealth();
        }
        List<DiscoveredResource> list = discoverResources(account);
        int healthy = (int) list.stream().filter(r -> "HEALTHY".equals(r.status())).count();
        int degraded = list.size() - healthy;
        double score = list.isEmpty() ? 100.0 : Math.round((healthy * 100.0 / list.size()) * 10.0) / 10.0;
        return new CloudHealth(CloudProvider.GCP, score, list.size(), healthy, degraded,
                degraded == 0 ? "HEALTHY" : "DEGRADED", "LIVE_GCP_API",
                "Connected to Google Cloud Compute, Storage & Monitoring APIs");
    }

    @Override
    public List<CloudCostSample> fetchCosts() {
        return demoCosts();
    }

    private Double queryLatestGcpMetric(
            MetricServiceClient client,
            String projectId,
            String filter,
            TimeInterval interval
    ) {
        var paged = client.listTimeSeries(
                ProjectName.of(projectId),
                filter,
                interval,
                ListTimeSeriesRequest.TimeSeriesView.FULL
        );
        for (TimeSeries ts : paged.iterateAll()) {
            if (ts.getPointsCount() > 0) {
                Point latest = ts.getPoints(0);
                if (latest.getValue().hasDoubleValue()) {
                    return latest.getValue().getDoubleValue();
                }
                if (latest.getValue().hasInt64Value()) {
                    return (double) latest.getValue().getInt64Value();
                }
            }
        }
        return null;
    }

    private ServiceAccountCredentials extractCredentials(CloudAccount account) {
        try {
            String json = encryptionService.decrypt(account.getEncryptedMetadata());
            Map<?, ?> wrapper = objectMapper.readValue(json, Map.class);
            String saJson = Objects.toString(wrapper.get("gcpServiceAccountJson"), "");
            return ServiceAccountCredentials.fromStream(
                    new ByteArrayInputStream(saJson.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new CloudIntegrationException("Failed to decrypt GCP Service Account credentials: " + ex.getMessage(), ex);
        }
    }

    private List<DiscoveredResource> demoResources() {
        return List.of(
                new DiscoveredResource("gce-edge-proxy-us-central1", "gcp-edge-envoy-01", CloudProvider.GCP, "Compute Engine", "COMPUTE",
                        "us-central1", "HEALTHY", "n2-standard-4", 136.80, 99.99, "DEMO_SIMULATED",
                        Map.of("env", "production", "team", "edge")),
                new DiscoveredResource("gce-dev-sandbox-04", "gcp-idle-benchmark-vm", CloudProvider.GCP, "Compute Engine", "COMPUTE",
                        "us-east4", "HEALTHY", "n2-highmem-8", 318.40, 99.99, "DEMO_SIMULATED",
                        Map.of("env", "dev", "idleCandidate", "true")),
                new DiscoveredResource("gs-cloudpulse-ml-artifacts", "cloudpulse-ml-models", CloudProvider.GCP, "Cloud Storage", "STORAGE",
                        "us-central1", "HEALTHY", "Multi-Region", 74.10, 100.0, "DEMO_SIMULATED",
                        Map.of("versioning", "enabled")),
                new DiscoveredResource("cloudsql-metrics-replica", "gcp-analytics-pg", CloudProvider.GCP, "Cloud SQL", "DATABASE",
                        "us-central1", "HEALTHY", "db-custom-4-16384", 264.00, 99.99, "DEMO_SIMULATED",
                        Map.of("ha", "regional")),
                new DiscoveredResource("gke-autopilot-eu-west1", "gke-global-observability", CloudProvider.GCP, "GKE", "KUBERNETES",
                        "europe-west1", "HEALTHY", "Autopilot", 415.00, 99.99, "DEMO_SIMULATED",
                        Map.of("k8sVersion", "1.31"))
        );
    }

    private ResourceMetricSnapshot demoMetricSnapshot(String resourceId) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (resourceId.startsWith("gs-")) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.GCP,
                    null, null, round(38.5 + rng.nextDouble(-1.0, 1.5)),
                    round(54.0 + rng.nextDouble(-6.0, 10.0)), round(78.0 + rng.nextDouble(-8.0, 14.0)),
                    round(15.0 + rng.nextDouble(-2.0, 4.0)), 100.0, "DEMO_SIMULATED", Instant.now());
        }
        if ("gce-dev-sandbox-04".equals(resourceId)) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.GCP,
                    round(2.8 + rng.nextDouble(-0.8, 1.5)), round(9.4 + rng.nextDouble(-1.0, 1.5)),
                    round(18.0 + rng.nextDouble(-0.2, 0.3)),
                    round(1.9 + rng.nextDouble(-0.4, 0.7)), round(1.4 + rng.nextDouble(-0.3, 0.6)),
                    round(9.0 + rng.nextDouble(-1.0, 2.0)), 99.99, "DEMO_SIMULATED", Instant.now());
        }
        return new ResourceMetricSnapshot(resourceId, CloudProvider.GCP,
                round(39.0 + rng.nextDouble(-4.0, 7.0)), round(52.0 + rng.nextDouble(-3.0, 5.0)),
                round(41.0 + rng.nextDouble(-0.5, 0.8)),
                round(108.0 + rng.nextDouble(-14.0, 18.0)), round(95.0 + rng.nextDouble(-12.0, 16.0)),
                round(17.0 + rng.nextDouble(-2.0, 4.0)), 99.99, "DEMO_SIMULATED", Instant.now());
    }

    private List<CloudCostSample> demoCosts() {
        List<CloudCostSample> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 29; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            double wave = Math.sin(i * 0.25 + 1.1) * 9.0;
            list.add(new CloudCostSample(CloudProvider.GCP, "Compute Engine", "us-central1", round(82.0 + wave + (29 - i) * 0.25), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.GCP, "GKE Autopilot", "europe-west1", round(36.0 + wave * 0.2), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.GCP, "Cloud Storage", "us-central1", round(11.0 + (29 - i) * 0.05), "USD", d, "DEMO_SIMULATED"));
        }
        return list;
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
