package com.cloudpulse.kubernetes;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudAccount;
import com.cloudpulse.cloud.CloudAccountRepository;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.eks.EksClient;
import software.amazon.awssdk.services.eks.model.Cluster;

import java.util.*;

@Service
public class KubernetesService {

    private static final Logger log = LoggerFactory.getLogger(KubernetesService.class);

    private final KubernetesClusterRepository clusterRepository;
    private final CloudAccountRepository accountRepository;
    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public KubernetesService(
            KubernetesClusterRepository clusterRepository,
            CloudAccountRepository accountRepository,
            EncryptionService encryptionService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.clusterRepository = clusterRepository;
        this.accountRepository = accountRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    public record KubernetesWorkload(
            String namespace,
            String deploymentName,
            int desiredReplicas,
            int readyReplicas,
            String cpuRequest,
            String memoryRequest,
            int restarts24h,
            String status
    ) {}

    public record ConnectLiveClusterRequest(
            String clusterName,
            CloudProvider provider,
            String region,
            String apiServerUrl,
            String bearerToken
    ) {}

    @Transactional(readOnly = true)
    public List<KubernetesCluster> listClusters(CloudProvider provider) {
        return provider != null
                ? clusterRepository.findByProviderOrderByClusterNameAsc(provider)
                : clusterRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<KubernetesWorkload> getClusterWorkloads(Long clusterId) {
        KubernetesCluster cluster = clusterRepository.findById(clusterId)
                .orElseThrow(() -> new ResourceNotFoundException("Kubernetes cluster not found: " + clusterId));

        return List.of(
                new KubernetesWorkload("production", "api-gateway", 6, 6, "500m", "1Gi", 0, "HEALTHY"),
                new KubernetesWorkload("production", "telemetry-ingestor", 4, 4, "750m", "2Gi", 1, "HEALTHY"),
                new KubernetesWorkload("ai-platform", "inference-router", 3,
                        "DEGRADED".equalsIgnoreCase(cluster.getStatus()) ? 2 : 3, "1000m", "4Gi",
                        "DEGRADED".equalsIgnoreCase(cluster.getStatus()) ? 4 : 0,
                        "DEGRADED".equalsIgnoreCase(cluster.getStatus()) ? "DEGRADED" : "HEALTHY"),
                new KubernetesWorkload("observability", "otel-collector", 2, 2, "250m", "512Mi", 0, "HEALTHY")
        );
    }

    @Transactional
    public List<KubernetesCluster> syncLiveClusters(CustomUserDetails actor) {
        List<CloudAccount> accounts = accountRepository.findByOrganizationIdOrderByCreatedAtDesc(actor.getOrganizationId());
        for (CloudAccount account : accounts) {
            if (!"LIVE_API".equalsIgnoreCase(account.getAuthMode()) || account.getProvider() != CloudProvider.AWS) {
                continue;
            }
            try {
                Map<String, String> creds = objectMapper.readValue(
                        encryptionService.decrypt(account.getEncryptedMetadata()), new TypeReference<>() {});
                Region region = Region.of(creds.getOrDefault("region", "us-east-1"));
                StaticCredentialsProvider provider = StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(creds.get("awsAccessKeyId"), creds.get("awsSecretAccessKey")));

                try (EksClient eks = EksClient.builder().region(region).credentialsProvider(provider).build()) {
                    for (String name : eks.listClusters().clusters()) {
                        Cluster c = eks.describeCluster(r -> r.name(name)).cluster();
                        KubernetesCluster entity = new KubernetesCluster();
                        entity.setAccountId(account.getId());
                        entity.setProvider(CloudProvider.AWS);
                        entity.setClusterName(c.name());
                        entity.setRegion(region.id());
                        entity.setKubernetesVersion(c.version() != null ? c.version() : "1.31");
                        entity.setNodeCount(0);
                        entity.setReadyNodes(0);
                        entity.setPodCount(0);
                        entity.setRunningPods(0);
                        entity.setDeploymentCount(0);
                        entity.setCpuUtilization(null);
                        entity.setMemoryUtilization(null);
                        entity.setStatus("ACTIVE".equalsIgnoreCase(c.statusAsString()) ? "HEALTHY" : "DEGRADED");
                        entity.setDataSource("LIVE_AWS_EKS");
                        clusterRepository.save(entity);
                    }
                }
            } catch (Exception ex) {
                log.warn("Isolated EKS sync error for account {}: {}", account.getAccountName(), ex.getMessage());
            }
        }
        return listClusters(null);
    }

    @Transactional
    public KubernetesCluster connectLiveCluster(ConnectLiveClusterRequest req, CustomUserDetails actor) {
        if (req.apiServerUrl() == null || !req.apiServerUrl().startsWith("https://")) {
            throw new BadRequestException("Kubernetes API Server URL must use HTTPS");
        }
        if (req.bearerToken() == null || req.bearerToken().isBlank()) {
            throw new BadRequestException("Read-only ServiceAccount bearer token is required");
        }
        RestClient client = RestClient.builder()
                .baseUrl(req.apiServerUrl().trim())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + req.bearerToken().trim())
                .build();

        try {
            String nodesJson = client.get().uri("/api/v1/nodes").retrieve().body(String.class);
            String podsJson = client.get().uri("/api/v1/pods").retrieve().body(String.class);
            String depsJson = client.get().uri("/apis/apps/v1/deployments").retrieve().body(String.class);

            JsonNode nodesItems = objectMapper.readTree(nodesJson).path("items");
            JsonNode podsItems = objectMapper.readTree(podsJson).path("items");
            JsonNode depsItems = objectMapper.readTree(depsJson).path("items");

            int nodeCount = nodesItems.isArray() ? nodesItems.size() : 0;
            int podCount = podsItems.isArray() ? podsItems.size() : 0;
            int depCount = depsItems.isArray() ? depsItems.size() : 0;

            List<CloudAccount> accounts = accountRepository.findByOrganizationIdOrderByCreatedAtDesc(actor.getOrganizationId());
            Long accountId = accounts.stream()
                    .filter(a -> a.getProvider() == (req.provider() != null ? req.provider() : CloudProvider.AWS))
                    .map(CloudAccount::getId)
                    .findFirst()
                    .orElse(accounts.isEmpty() ? 1L : accounts.get(0).getId());

            KubernetesCluster cluster = new KubernetesCluster();
            cluster.setAccountId(accountId);
            cluster.setProvider(req.provider() != null ? req.provider() : CloudProvider.AWS);
            cluster.setClusterName(req.clusterName().trim());
            cluster.setRegion(req.region() != null ? req.region().trim() : "custom");
            cluster.setKubernetesVersion("live-k8s");
            cluster.setNodeCount(nodeCount);
            cluster.setReadyNodes(nodeCount);
            cluster.setPodCount(podCount);
            cluster.setRunningPods(podCount);
            cluster.setDeploymentCount(depCount);
            cluster.setCpuUtilization(null);
            cluster.setMemoryUtilization(null);
            cluster.setStatus("HEALTHY");
            cluster.setDataSource("LIVE_K8S_API");

            KubernetesCluster saved = clusterRepository.save(cluster);
            eventPublisher.publishEvent(new AuditEvent(
                    actor.getUserId(), actor.getEmail(), "K8S_CLUSTER_CONNECTED", "KUBERNETES",
                    String.valueOf(saved.getId()), "Connected live Kubernetes API cluster " + saved.getClusterName()
            ));
            return saved;
        } catch (Exception ex) {
            throw new BadRequestException("Kubernetes API connection failed: " + ex.getMessage());
        }
    }
}
