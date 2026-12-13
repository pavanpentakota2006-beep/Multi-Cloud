package com.cloudpulse.cloud.aws;

import com.cloudpulse.cloud.*;
import com.cloudpulse.cloud.dto.CloudDtos.*;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.CloudIntegrationException;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatch.CloudWatchClient;
import software.amazon.awssdk.services.cloudwatch.model.*;
import software.amazon.awssdk.services.costexplorer.CostExplorerClient;
import software.amazon.awssdk.services.costexplorer.model.DateInterval;
import software.amazon.awssdk.services.costexplorer.model.GetCostAndUsageRequest;
import software.amazon.awssdk.services.costexplorer.model.Granularity;
import software.amazon.awssdk.services.costexplorer.model.GroupDefinition;
import software.amazon.awssdk.services.costexplorer.model.GroupDefinitionType;
import software.amazon.awssdk.services.ec2.Ec2Client;
import software.amazon.awssdk.services.ec2.model.Instance;
import software.amazon.awssdk.services.rds.RdsClient;
import software.amazon.awssdk.services.rds.model.DBInstance;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.sts.StsClient;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class AwsCloudAdapter implements CloudAdapter {

    private final EncryptionService encryptionService;
    private final CloudRetryExecutor retryExecutor;
    private final ObjectMapper objectMapper;

    public AwsCloudAdapter(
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
        return CloudProvider.AWS;
    }

    @Override
    public void validateCredentials(ConnectCloudAccountRequest request) {
        if (!"LIVE_API".equalsIgnoreCase(request.authMode())) {
            return;
        }
        String accessKey = request.awsAccessKeyId();
        String secretKey = request.awsSecretAccessKey();
        if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
            throw new BadRequestException("AWS live mode requires both Access Key ID and Secret Access Key");
        }
        if (!accessKey.trim().matches("^(AKIA|ASIA)[A-Z0-9]{12,24}$")) {
            throw new BadRequestException("Invalid AWS Access Key ID format (expected AKIA/ASIA prefix)");
        }
        if (secretKey.trim().length() < 20) {
            throw new BadRequestException("Invalid AWS Secret Access Key length");
        }

        Region region = resolveRegion(request.region());
        try (StsClient sts = StsClient.builder()
                .region(region)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey.trim(), secretKey.trim())))
                .build()) {
            retryExecutor.executeWithRetry("aws-sts-validate", 2, 300L, () -> sts.getCallerIdentity());
        } catch (CloudIntegrationException ex) {
            throw new BadRequestException("AWS STS credential validation failed: " + ex.getMessage());
        } catch (Exception ex) {
            throw new BadRequestException("AWS credential validation rejected: " + ex.getMessage());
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
        AwsCredentialsBundle creds = decryptCreds(account);
        StaticCredentialsProvider provider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(creds.accessKeyId(), creds.secretAccessKey()));
        Region region = resolveRegion(creds.region());

        List<DiscoveredResource> resources = new ArrayList<>();
        retryExecutor.executeWithRetry("aws-discover-resources", 3, 400L, () -> {
            try (Ec2Client ec2 = Ec2Client.builder().region(region).credentialsProvider(provider).build()) {
                ec2.describeInstances().reservations().forEach(res -> {
                    for (Instance inst : res.instances()) {
                        String name = inst.tags().stream()
                                .filter(t -> "Name".equalsIgnoreCase(t.key()))
                                .map(software.amazon.awssdk.services.ec2.model.Tag::value)
                                .findFirst().orElse(inst.instanceId());
                        String state = inst.state() != null ? inst.state().nameAsString().toUpperCase() : "UNKNOWN";
                        String mappedStatus = "RUNNING".equals(state) ? "HEALTHY" : "STOPPED".equals(state) ? "STOPPED" : "WARNING";
                        resources.add(new DiscoveredResource(
                                inst.instanceId(),
                                name,
                                CloudProvider.AWS,
                                "EC2",
                                "COMPUTE",
                                region.id(),
                                mappedStatus,
                                inst.instanceTypeAsString(),
                                null,
                                "HEALTHY".equals(mappedStatus) ? 99.95 : null,
                                "LIVE_AWS_API",
                                Map.of("vpcId", Objects.toString(inst.vpcId(), "default"))
                        ));
                    }
                });
            }
            try (S3Client s3 = S3Client.builder().region(region).credentialsProvider(provider).build()) {
                for (Bucket bucket : s3.listBuckets().buckets()) {
                    resources.add(new DiscoveredResource(
                            "arn:aws:s3:::" + bucket.name(),
                            bucket.name(),
                            CloudProvider.AWS,
                            "S3",
                            "STORAGE",
                            region.id(),
                            "HEALTHY",
                            "Standard",
                            null,
                            99.99,
                            "LIVE_AWS_API",
                            Map.of("service", "s3")
                    ));
                }
            }
            try (RdsClient rds = RdsClient.builder().region(region).credentialsProvider(provider).build()) {
                for (DBInstance db : rds.describeDBInstances().dbInstances()) {
                    String status = "available".equalsIgnoreCase(db.dbInstanceStatus()) ? "HEALTHY" : "WARNING";
                    resources.add(new DiscoveredResource(
                            db.dbInstanceIdentifier(),
                            db.dbInstanceIdentifier(),
                            CloudProvider.AWS,
                            "RDS",
                            "DATABASE",
                            region.id(),
                            status,
                            db.dbInstanceClass(),
                            null,
                            99.95,
                            "LIVE_AWS_API",
                            Map.of("engine", Objects.toString(db.engine(), "postgres"))
                    ));
                }
            }
            return resources;
        });
        return resources;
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
        AwsCredentialsBundle creds = decryptCreds(account);
        Region region = resolveRegion(creds.region());
        StaticCredentialsProvider provider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(creds.accessKeyId(), creds.secretAccessKey()));

        return retryExecutor.executeWithRetry("aws-cloudwatch-metrics", 2, 350L, () -> {
            try (CloudWatchClient cw = CloudWatchClient.builder().region(region).credentialsProvider(provider).build()) {
                Instant end = Instant.now();
                Instant start = end.minus(15, ChronoUnit.MINUTES);
                Double cpu = queryCloudWatchAverage(cw, "AWS/EC2", "CPUUtilization", "InstanceId", resourceId, start, end);
                Double netIn = queryCloudWatchAverage(cw, "AWS/EC2", "NetworkIn", "InstanceId", resourceId, start, end);
                Double netOut = queryCloudWatchAverage(cw, "AWS/EC2", "NetworkOut", "InstanceId", resourceId, start, end);

                return new ResourceMetricSnapshot(
                        resourceId,
                        CloudProvider.AWS,
                        cpu,
                        null, // CloudWatch default EC2 metrics require CWAgent for RAM; never fabricate as 0
                        null,
                        netIn != null ? Math.round((netIn / 125_000.0) * 100.0) / 100.0 : null,
                        netOut != null ? Math.round((netOut / 125_000.0) * 100.0) / 100.0 : null,
                        null,
                        cpu != null ? 99.95 : null,
                        "LIVE_AWS_API",
                        Instant.now()
                );
            }
        });
    }

    @Override
    public CloudHealth getHealth() {
        return new CloudHealth(CloudProvider.AWS, 98.0, 6, 5, 1, "HEALTHY", "DEMO_SIMULATED",
                "Simulated AWS telemetry preview");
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
        return new CloudHealth(CloudProvider.AWS, score, list.size(), healthy, degraded,
                degraded == 0 ? "HEALTHY" : "DEGRADED", "LIVE_AWS_API",
                "Connected to AWS STS/EC2/S3/RDS/CloudWatch");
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
        AwsCredentialsBundle creds = decryptCreds(account);
        StaticCredentialsProvider provider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(creds.accessKeyId(), creds.secretAccessKey()));
        return retryExecutor.executeWithRetry("aws-cost-explorer", 2, 400L, () -> {
            try (CostExplorerClient ce = CostExplorerClient.builder()
                    .region(Region.US_EAST_1)
                    .credentialsProvider(provider)
                    .build()) {
                LocalDate end = LocalDate.now();
                LocalDate start = end.minusDays(14);
                var response = ce.getCostAndUsage(GetCostAndUsageRequest.builder()
                        .timePeriod(DateInterval.builder().start(start.toString()).end(end.toString()).build())
                        .granularity(Granularity.DAILY)
                        .metrics("UnblendedCost")
                        .groupBy(GroupDefinition.builder().type(GroupDefinitionType.DIMENSION).key("SERVICE").build())
                        .build());

                List<CloudCostSample> samples = new ArrayList<>();
                response.resultsByTime().forEach(r -> {
                    LocalDate date = LocalDate.parse(r.timePeriod().start());
                    r.groups().forEach(g -> {
                        String svc = g.keys().isEmpty() ? "AWS Service" : g.keys().get(0);
                        String amt = g.metrics().get("UnblendedCost").amount();
                        double value = Double.parseDouble(amt);
                        if (value > 0.01) {
                            samples.add(new CloudCostSample(CloudProvider.AWS, svc, creds.region(),
                                    Math.round(value * 100.0) / 100.0, "USD", date, "LIVE_AWS_API"));
                        }
                    });
                });
                return samples;
            }
        });
    }

    private Double queryCloudWatchAverage(
            CloudWatchClient cw,
            String namespace,
            String metricName,
            String dimName,
            String dimVal,
            Instant start,
            Instant end
    ) {
        GetMetricStatisticsResponse stats = cw.getMetricStatistics(GetMetricStatisticsRequest.builder()
                .namespace(namespace)
                .metricName(metricName)
                .dimensions(Dimension.builder().name(dimName).value(dimVal).build())
                .startTime(start)
                .endTime(end)
                .period(300)
                .statistics(Statistic.AVERAGE)
                .build());
        return stats.datapoints().stream()
                .max(Comparator.comparing(Datapoint::timestamp))
                .map(Datapoint::average)
                .orElse(null);
    }

    private AwsCredentialsBundle decryptCreds(CloudAccount account) {
        try {
            String json = encryptionService.decrypt(account.getEncryptedMetadata());
            Map<String, String> map = objectMapper.readValue(json, new TypeReference<>() {});
            return new AwsCredentialsBundle(
                    map.getOrDefault("awsAccessKeyId", ""),
                    map.getOrDefault("awsSecretAccessKey", ""),
                    map.getOrDefault("region", "us-east-1")
            );
        } catch (Exception e) {
            throw new CloudIntegrationException("Failed to decrypt AWS credentials reference", e);
        }
    }

    private Region resolveRegion(String region) {
        if (region == null || region.isBlank()) {
            return Region.US_EAST_1;
        }
        return Region.of(region.trim());
    }

    private List<DiscoveredResource> demoResources() {
        return List.of(
                new DiscoveredResource("i-0a91f4c2b8e1102a1", "prod-api-gateway-ec2", CloudProvider.AWS, "EC2", "COMPUTE",
                        "us-east-1", "HEALTHY", "c6i.2xlarge", 268.40, 99.98, "DEMO_SIMULATED",
                        Map.of("env", "production", "team", "platform")),
                new DiscoveredResource("i-0b44e81d77c2091b4", "ml-inference-worker-02", CloudProvider.AWS, "EC2", "COMPUTE",
                        "us-east-1", "CRITICAL", "g5.xlarge", 724.00, 99.42, "DEMO_SIMULATED",
                        Map.of("env", "production", "team", "ai-core")),
                new DiscoveredResource("i-0f88c23a10d9984e7", "staging-legacy-batch", CloudProvider.AWS, "EC2", "COMPUTE",
                        "us-west-2", "HEALTHY", "m6i.xlarge", 142.80, 99.99, "DEMO_SIMULATED",
                        Map.of("env", "staging", "idleCandidate", "true")),
                new DiscoveredResource("rds-prod-orders-pg16", "orders-primary-rds", CloudProvider.AWS, "RDS", "DATABASE",
                        "us-east-1", "HEALTHY", "db.r6g.large", 385.50, 99.99, "DEMO_SIMULATED",
                        Map.of("engine", "postgresql-16", "multiAz", "true")),
                new DiscoveredResource("s3-cloudpulse-telemetry-archive", "telemetry-datalake-s3", CloudProvider.AWS, "S3", "STORAGE",
                        "us-east-1", "WARNING", "Standard-IA", 118.20, 100.0, "DEMO_SIMULATED",
                        Map.of("publicAccessCheck", "review-required")),
                new DiscoveredResource("eks-prod-us-east-1", "prod-eks-core-cluster", CloudProvider.AWS, "EKS", "KUBERNETES",
                        "us-east-1", "HEALTHY", "3x m6i.large", 490.00, 99.97, "DEMO_SIMULATED",
                        Map.of("k8sVersion", "1.31"))
        );
    }

    private ResourceMetricSnapshot demoMetricSnapshot(String resourceId) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (resourceId.startsWith("s3-")) {
            // Storage buckets intentionally do not have CPU/Memory metrics (must stay null, never 0)
            return new ResourceMetricSnapshot(resourceId, CloudProvider.AWS,
                    null, null, round(61.0 + rng.nextDouble(-1.5, 2.0)),
                    round(85.0 + rng.nextDouble(-12.0, 22.0)), round(140.0 + rng.nextDouble(-15.0, 28.0)),
                    round(18.0 + rng.nextDouble(-3.0, 5.0)), 99.99, "DEMO_SIMULATED", Instant.now());
        }
        if ("i-0b44e81d77c2091b4".equals(resourceId)) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.AWS,
                    round(91.5 + rng.nextDouble(-2.0, 5.5)), round(84.2 + rng.nextDouble(-2.0, 3.0)),
                    round(68.4 + rng.nextDouble(-0.5, 1.0)),
                    round(310.0 + rng.nextDouble(-30.0, 45.0)), round(420.0 + rng.nextDouble(-25.0, 50.0)),
                    round(145.0 + rng.nextDouble(-15.0, 30.0)), 99.42, "DEMO_SIMULATED", Instant.now());
        }
        if ("i-0f88c23a10d9984e7".equals(resourceId)) {
            return new ResourceMetricSnapshot(resourceId, CloudProvider.AWS,
                    round(4.2 + rng.nextDouble(-1.2, 2.5)), round(11.8 + rng.nextDouble(-1.5, 2.0)),
                    round(24.0 + rng.nextDouble(-0.4, 0.4)),
                    round(3.4 + rng.nextDouble(-0.8, 1.4)), round(2.1 + rng.nextDouble(-0.5, 1.0)),
                    round(12.0 + rng.nextDouble(-2.0, 3.0)), 99.99, "DEMO_SIMULATED", Instant.now());
        }
        return new ResourceMetricSnapshot(resourceId, CloudProvider.AWS,
                round(48.0 + rng.nextDouble(-6.0, 9.0)), round(62.5 + rng.nextDouble(-4.0, 6.0)),
                round(51.0 + rng.nextDouble(-0.5, 1.2)),
                round(125.0 + rng.nextDouble(-18.0, 26.0)), round(98.0 + rng.nextDouble(-12.0, 22.0)),
                round(22.0 + rng.nextDouble(-4.0, 7.0)), 99.98, "DEMO_SIMULATED", Instant.now());
    }

    private List<CloudCostSample> demoCosts() {
        List<CloudCostSample> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 29; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            double wave = Math.sin(i * 0.35) * 14.0;
            list.add(new CloudCostSample(CloudProvider.AWS, "Amazon EC2", "us-east-1", round(135.0 + wave + (29 - i) * 0.6), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.AWS, "Amazon RDS", "us-east-1", round(52.0 + wave * 0.2), "USD", d, "DEMO_SIMULATED"));
            list.add(new CloudCostSample(CloudProvider.AWS, "Amazon S3", "us-east-1", round(18.5 + (29 - i) * 0.12), "USD", d, "DEMO_SIMULATED"));
        }
        return list;
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private record AwsCredentialsBundle(String accessKeyId, String secretAccessKey, String region) {}
}
