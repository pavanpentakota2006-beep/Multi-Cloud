package com.cloudpulse.cloud.azure;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenRequestContext;
import com.azure.core.management.AzureEnvironment;
import com.azure.core.management.profile.AzureProfile;
import com.azure.core.util.Context;
import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.monitor.query.MetricsQueryClient;
import com.azure.monitor.query.MetricsQueryClientBuilder;
import com.azure.monitor.query.models.*;
import com.azure.resourcemanager.compute.ComputeManager;
import com.azure.resourcemanager.compute.models.VirtualMachine;
import com.azure.resourcemanager.storage.StorageManager;
import com.azure.resourcemanager.storage.models.StorageAccount;
import com.cloudpulse.cloud.*;
import com.cloudpulse.cloud.dto.CloudDtos.*;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.CloudIntegrationException;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class AzureCloudAdapter implements CloudAdapter {

    private final EncryptionService encryptionService;
    private final CloudRetryExecutor retryExecutor;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public AzureCloudAdapter(
            EncryptionService encryptionService,
            CloudRetryExecutor retryExecutor,
            ObjectMapper objectMapper
    ) {
        this.encryptionService = encryptionService;
        this.retryExecutor = retryExecutor;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().baseUrl("https://management.azure.com").build();
    }

    @Override
    public CloudProvider getProvider() {
        return CloudProvider.AZURE;
    }

    @Override
    public void validateCredentials(ConnectCloudAccountRequest request) {
        if (!"LIVE_API".equalsIgnoreCase(request.authMode())) {
            return;
        }
        if (isBlank(request.azureTenantId()) || isBlank(request.azureClientId())
                || isBlank(request.azureClientSecret()) || isBlank(request.externalAccountId())) {
            throw new BadRequestException("Azure live mode requires Tenant ID, Client ID, Client Secret, and Subscription ID");
        }
        String uuidPattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";
        if (!request.azureTenantId().trim().matches(uuidPattern)
                || !request.azureClientId().trim().matches(uuidPattern)
                || !request.externalAccountId().trim().matches(uuidPattern)) {
            throw new BadRequestException("Azure Tenant ID, Client ID, and Subscription ID must be valid UUIDs");
        }

        try {
            ClientSecretCredential credential = new ClientSecretCredentialBuilder()
                    .tenantId(request.azureTenantId().trim())
                    .clientId(request.azureClientId().trim())
                    .clientSecret(request.azureClientSecret().trim())
                    .build();

            retryExecutor.executeWithRetry("azure-aad-token", 2, 300L, () ->
                    credential.getToken(new TokenRequestContext()
                            .addScopes("https://management.azure.com/.default")).block());
        } catch (Exception ex) {
            throw new BadRequestException("Azure Service Principal authentication failed: " + ex.getMessage());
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
        AzureCreds creds = decryptCreds(account);
        ClientSecretCredential credential = buildCredential(creds);
        AzureProfile profile = new AzureProfile(creds.tenantId(), creds.subscriptionId(), AzureEnvironment.AZURE);

        return retryExecutor.executeWithRetry("azure-discover-resources", 3, 400L, () -> {
            List<DiscoveredResource> list = new ArrayList<>();
            ComputeManager compute = ComputeManager.authenticate(credential, profile);
            for (VirtualMachine vm : compute.virtualMachines().list()) {
                String powerState = vm.powerState() != null ? vm.powerState().toString() : "";
                String status = powerState.toLowerCase().contains("running") ? "HEALTHY" : "WARNING";
                list.add(new DiscoveredResource(
                        vm.id(),
                        vm.name(),
                        CloudProvider.AZURE,
                        "Azure VM",
                        "COMPUTE",
                        vm.regionName(),
                        status,
                        vm.size() != null ? vm.size().toString() : "Standard",
                        null,
                        "HEALTHY".equals(status) ? 99.95 : null,
                        "LIVE_AZURE_API",
                        Map.of("resourceGroup", vm.resourceGroupName())
                ));
            }
            StorageManager storage = StorageManager.authenticate(credential, profile);
            for (StorageAccount sa : storage.storageAccounts().list()) {
                list.add(new DiscoveredResource(
                        sa.id(),
                        sa.name(),
                        CloudProvider.AZURE,
                        "Blob Storage",
                        "STORAGE",
                        sa.regionName(),
                        "HEALTHY",
                        sa.skuType() != null ? sa.skuType().name().toString() : "Standard_LRS",
                        null,
                        99.99,
                        "LIVE_AZURE_API",
                        Map.of("resourceGroup", sa.resourceGroupName())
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
        if (!resourceId.startsWith("/subscriptions/")) {
            return new ResourceMetricSnapshot(
                    resourceId, CloudProvider.AZURE, null, null, null, null, null, null, null,
                    "LIVE_AZURE_API", Instant.now()
            );
        }
        AzureCreds creds = decryptCreds(account);
        ClientSecretCredential credential = buildCredential(creds);

        return retryExecutor.executeWithRetry("azure-monitor-metrics", 2, 350L, () -> {
            MetricsQueryClient metricsClient = new MetricsQueryClientBuilder()
                    .credential(credential)
                    .buildClient();

            boolean isVm = resourceId.contains("Microsoft.Compute/virtualMachines");
            List<String> metricNames = isVm
                    ? List.of("Percentage CPU", "Network In Total", "Network Out Total")
                    : List.of("Availability");

            MetricsQueryOptions options = new MetricsQueryOptions()
                    .setTimeInterval(new QueryTimeInterval(Duration.ofMinutes(15)))
                    .setGranularity(Duration.ofMinutes(5))
                    .setAggregations(AggregationType.AVERAGE, AggregationType.TOTAL);

            MetricsQueryResult result = metricsClient
                    .queryResourceWithResponse(resourceId, metricNames, options, Context.NONE)
                    .getValue();

            Double cpu = isVm ? extractMetricValue(result, "Percentage CPU", true) : null;
            Double netInBytes = isVm ? extractMetricValue(result, "Network In Total", false) : null;
            Double netOutBytes = isVm ? extractMetricValue(result, "Network Out Total", false) : null;
            Double availability = !isVm ? extractMetricValue(result, "Availability", true) : (cpu != null ? 99.95 : null);

            return new ResourceMetricSnapshot(
                    resourceId,
                    CloudProvider.AZURE,
                    cpu != null ? round(cpu) : null,
                    null, // Azure VM memory requires Guest Agent / VM Insights; keep null when absent
                    null,
                    netInBytes != null ? round(netInBytes / (300.0 * 125_000.0)) : null,
                    netOutBytes != null ? round(netOutBytes / (300.0 * 125_000.0)) : null,
                    null,
                    availability != null ? round(availability) : null,
                    "LIVE_AZURE_API",
                    Instant.now()
            );
        });
    }

    @Override
    public CloudHealth getHealth() {
        return new CloudHealth(CloudProvider.AZURE, 95.0, 5, 4, 1, "DEGRADED", "DEMO_SIMULATED",
                "Simulated Azure telemetry preview");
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
        return new CloudHealth(CloudProvider.AZURE, score, list.size(), healthy, degraded,
                degraded == 0 ? "HEALTHY" : "DEGRADED", "LIVE_AZURE_API",
                "Connected to Azure Resource Manager & Azure Monitor");
    }

    @Override
    public List<CloudCostSample> fetchCosts() {
        return demoCosts();
    }

    @Override
    public List<CloudCostSample> fetchCosts(CloudAccount account) {
        if (!"LIVE_API".equalsIgnoreCase(account.getAuthMode())) {
            return demoCosts();
        }
        AzureCreds creds = decryptCreds(account);
        ClientSecretCredential credential = buildCredential(creds);

        return retryExecutor.executeWithRetry("azure-cost-management", 2, 400L, () -> {
            AccessToken token = credential.getToken(new TokenRequestContext()
                    .addScopes("https://management.azure.com/.default")).block();
            if (token == null) {
                throw new CloudIntegrationException("Unable to acquire Azure AD token for Cost Management");
            }

            OffsetDateTime end = OffsetDateTime.now();
            OffsetDateTime start = end.minusDays(14);
            Map<String, Object> body = Map.of(
                    "type", "Usage",
                    "timeframe", "Custom",
                    "timePeriod", Map.of("from", start.toString(), "to", end.toString()),
                    "dataset", Map.of(
                            "granularity", "Daily",
                            "aggregation", Map.of("totalCost", Map.of("name", "Cost", "function", "Sum")),
                            "grouping", List.of(Map.of("type", "Dimension", "name", "ServiceName"))
                    )
            );

            String raw = restClient.post()
                    .uri("/subscriptions/{subId}/providers/Microsoft.CostManagement/query?api-version=2023-11-01",
                            creds.subscriptionId())
                    .header("Authorization", "Bearer " + token.getToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            return parseAzureCostResponse(raw);
        });
    }

    List<CloudCostSample> parseAzureCostResponse(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode rows = root.path("properties").path("rows");
            List<CloudCostSample> samples = new ArrayList<>();
            if (rows.isArray()) {
                for (JsonNode row : rows) {
                    if (row.size() >= 3) {
                        double cost = row.get(0).asDouble(0.0);
                        String dateStr = row.get(1).asText();
                        String service = row.get(2).asText("Azure Service");
                        LocalDate date = dateStr.length() == 8
                                ? LocalDate.of(
                                        Integer.parseInt(dateStr.substring(0, 4)),
                                        Integer.parseInt(dateStr.substring(4, 6)),
                                        Integer.parseInt(dateStr.substring(6, 8)))
                                : LocalDate.parse(dateStr.substring(0, 10));
                        if (cost > 0.01) {
                            samples.add(new CloudCostSample(
                                    CloudProvider.AZURE, service, "global", round(cost), "USD", date, "LIVE_AZURE_API"));
                        }
                    }
                }
            }
            return samples;
        } catch (Exception ex) {
            throw new CloudIntegrationException("Failed to parse Azure Cost Management response: " + ex.getMessage(), ex);
        }
    }

    private Double extractMetricValue(MetricsQueryResult result, String metricName, boolean preferAverage) {
        MetricResult metric = result.getMetricByName(metricName);
        if (metric == null || metric.getTimeSeries() == null) {
            return null;
        }
        return metric.getTimeSeries().stream()
                .flatMap(ts -> ts.getValues().stream())
                .max(Comparator.comparing(MetricValue::getTimeStamp))
                .map(v -> preferAverage ? v.getAverage() : (v.getTotal() != null ? v.getTotal() : v.getAverage()))
                .orElse(null);
    }

    private ClientSecretCredential buildCredential(AzureCreds creds) {
        return new ClientSecretCredentialBuilder()
                .tenantId(creds.tenantId())
                .clientId(creds.clientId())
                .clientSecret(creds.clientSecret())
                .build();
    }

    private AzureCreds decryptCreds(CloudAccount account) {
        try {
            String json = encryptionService.decrypt(account.getEncryptedMetadata());
            Map<String, String> map = objectMapper.readValue(json, new TypeReference<>() {});
            return new AzureCreds(
                    map.getOrDefault("azureTenantId", ""),
                    map.getOrDefault("azureClientId", ""),
                    map.getOrDefault("azureClientSecret", ""),
                    account.getExternalAccountId()
            );
        } catch (Exception e) {
            throw new CloudIntegrationException("Failed to decrypt Azure credentials reference", e);
        }
    }

    private List<DiscoveredResource> demoResources() {
        return List.of(
                new DiscoveredResource("az-vm-checkout-01", "az-checkout-engine-vm", CloudProvider.AZURE, "Azure VM", "COMPUTE",
                        "eastus", "HEALTHY", "Standard_D4s_v5", 198.20, 99.96, "DEMO_SIMULATED",
                        Map.of("env", "production", "team", "payments")),
                new DiscoveredResource("az-vm-analytics-02", "az-spark-executor-vm", CloudProvider.AZURE, "Azure VM", "COMPUTE",
                        "eastus", "WARNING", "Standard_E8s_v5", 412.60, 99.78, "DEMO_SIMULATED",
                        Map.of("env", "production", "team", "data")),
                new DiscoveredResource("az-blob-backups-prod", "azprodbackups01", CloudProvider.AZURE, "Blob Storage", "STORAGE",
                        "westus2", "HEALTHY", "Standard_GRS", 94.30, 99.99, "DEMO_SIMULATED",
                        Map.of("tier", "Cool", "encryption", "AES256")),
                new DiscoveredResource("az-sql-ledger-01", "az-ledger-sqldb", CloudProvider.AZURE, "Azure SQL", "DATABASE",
                        "eastus", "HEALTHY", "GP_Gen5_4", 329.00, 99.99, "DEMO_SIMULATED",
                        Map.of("backup", "geo-redundant")),
                new DiscoveredResource("aks-prod-eastus", "aks-enterprise-mesh", CloudProvider.AZURE, "AKS", "KUBERNETES",
                        "eastus", "HEALTHY", "4x D4s_v5", 540.00, 99.94, "DEMO_SIMULATED",
                        Map.of("k8sVersion", "1.30"))
        );
    }

    private ResourceMetricSnapshot demoMetricSnapshot(String resourceId) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (resourceId.contains("blob")) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.AZURE,
                    null, null, round(47.8 + rng.nextDouble(-1.0, 1.5)),
                    round(42.0 + rng.nextDouble(-8.0, 12.0)), round(64.0 + rng.nextDouble(-10.0, 14.0)),
                    round(21.0 + rng.nextDouble(-3.0, 5.0)), 99.99, "DEMO_SIMULATED", Instant.now());
        }
        if ("az-vm-analytics-02".equals(resourceId)) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.AZURE,
                    round(76.4 + rng.nextDouble(-3.5, 6.0)), round(89.1 + rng.nextDouble(-2.5, 4.0)),
                    round(73.0 + rng.nextDouble(-0.5, 1.0)),
                    round(215.0 + rng.nextDouble(-20.0, 32.0)), round(188.0 + rng.nextDouble(-18.0, 28.0)),
                    round(64.0 + rng.nextDouble(-8.0, 12.0)), 99.78, "DEMO_SIMULATED", Instant.now());
        }
        return new ResourceMetricSnapshot(resourceId, CloudProvider.AZURE,
                round(42.0 + rng.nextDouble(-5.0, 8.0)), round(58.0 + rng.nextDouble(-4.0, 5.0)),
                round(44.0 + rng.nextDouble(-0.5, 1.0)),
                round(92.0 + rng.nextDouble(-12.0, 18.0)), round(84.0 + rng.nextDouble(-10.0, 15.0)),
                round(26.0 + rng.nextDouble(-3.0, 6.0)), 99.96, "DEMO_SIMULATED", Instant.now());
    }

    private List<CloudCostSample> demoCosts() {
        List<CloudCostSample> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 29; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            double wave = Math.cos(i * 0.3) * 11.0;
            list.add(new CloudCostSample(CloudProvider.AZURE, "Virtual Machines", "eastus", round(98.0 + wave + (29 - i) * 0.35), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.AZURE, "Azure SQL Database", "eastus", round(41.0 + wave * 0.15), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.AZURE, "Blob Storage", "westus2", round(14.0 + (29 - i) * 0.08), "USD", d, "DEMO_SIMULATED"));
        }
        return list;
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private record AzureCreds(String tenantId, String clientId, String clientSecret, String subscriptionId) {}
}
