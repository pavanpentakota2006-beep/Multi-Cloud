package com.cloudpulse.cloud;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.dto.CloudDtos.*;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CloudService {

    private static final Logger log = LoggerFactory.getLogger(CloudService.class);

    private final Map<CloudProvider, CloudAdapter> adapters;
    private final CloudAccountRepository accountRepository;
    private final CloudRegionRepository regionRepository;
    private final CloudResourceRepository resourceRepository;
    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final boolean demoModeEnabled;

    public CloudService(
            List<CloudAdapter> adapterList,
            CloudAccountRepository accountRepository,
            CloudRegionRepository regionRepository,
            CloudResourceRepository resourceRepository,
            EncryptionService encryptionService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher,
            @Value("${cloudpulse.demo-mode:true}") boolean demoModeEnabled
    ) {
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(CloudAdapter::getProvider, Function.identity()));
        this.accountRepository = accountRepository;
        this.regionRepository = regionRepository;
        this.resourceRepository = resourceRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.demoModeEnabled = demoModeEnabled;
    }

    public CloudAdapter getAdapter(CloudProvider provider) {
        CloudAdapter adapter = adapters.get(provider);
        if (adapter == null) {
            throw new BadRequestException("Unsupported cloud provider: " + provider);
        }
        return adapter;
    }

    @Transactional(readOnly = true)
    public List<CloudAccountSummary> listAccounts(Long organizationId) {
        return accountRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public CloudAccountSummary connectAccount(ConnectCloudAccountRequest request, CustomUserDetails actor) {
        String authMode = (request.authMode() == null || request.authMode().isBlank())
                ? "DEMO_SIMULATED"
                : request.authMode().trim().toUpperCase(Locale.ROOT);

        if ("DEMO_SIMULATED".equals(authMode) && !demoModeEnabled) {
            throw new BadRequestException("Demo simulated accounts are disabled in production mode");
        }
        if (!"DEMO_SIMULATED".equals(authMode) && !"LIVE_API".equals(authMode)) {
            throw new BadRequestException("authMode must be DEMO_SIMULATED or LIVE_API");
        }

        CloudAdapter adapter = getAdapter(request.provider());
        adapter.validateCredentials(request);

        CloudAccount account = new CloudAccount();
        account.setOrganizationId(actor.getOrganizationId());
        account.setProvider(request.provider());
        account.setAccountName(request.accountName().trim());
        account.setExternalAccountId(request.externalAccountId().trim());
        account.setAuthMode(authMode);
        account.setStatus("CONNECTED");
        account.setCredentialReference(buildSafeCredentialReference(request, authMode));
        account.setEncryptedMetadata(encryptCredentialsPayload(request, authMode));
        account.setLastSyncedAt(Instant.now());

        CloudAccount saved = accountRepository.save(account);
        String defaultRegion = (request.region() != null && !request.region().isBlank())
                ? request.region().trim()
                : defaultRegionFor(request.provider());
        regionRepository.save(new CloudRegion(saved.getId(), defaultRegion, defaultRegion));

        syncSingleAccountSafely(saved);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "CLOUD_ACCOUNT_CONNECTED", "CLOUD_ACCOUNT",
                String.valueOf(saved.getId()),
                "Connected " + request.provider() + " (" + authMode + ") account " + request.accountName()
        ));

        return toSummary(saved);
    }

    @Transactional
    public void disconnectAccount(Long id, CustomUserDetails actor) {
        CloudAccount account = accountRepository.findByIdAndOrganizationId(id, actor.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found: " + id));
        accountRepository.delete(account);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "CLOUD_ACCOUNT_DISCONNECTED", "CLOUD_ACCOUNT",
                String.valueOf(id), "Disconnected " + account.getProvider() + " account " + account.getAccountName()
        ));
    }

    @Transactional
    public CloudAccountSummary syncAccount(Long id, CustomUserDetails actor) {
        CloudAccount account = accountRepository.findByIdAndOrganizationId(id, actor.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found: " + id));
        syncSingleAccountSafely(account);
        return toSummary(account);
    }

    /**
     * Synchronizes all connected cloud accounts with strict per-provider fault isolation.
     * Failure or disconnection in one provider never breaks sibling cloud providers.
     */
    @Transactional
    public List<CloudAccountSummary> syncAllAccounts(Long organizationId) {
        List<CloudAccount> accounts = accountRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
        for (CloudAccount account : accounts) {
            syncSingleAccountSafely(account);
        }
        return accounts.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<CloudHealth> getProvidersHealth(Long organizationId) {
        List<CloudAccount> accounts = accountRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
        List<CloudHealth> healthList = new ArrayList<>();

        for (CloudProvider provider : CloudProvider.values()) {
            List<CloudAccount> providerAccounts = accounts.stream()
                    .filter(a -> a.getProvider() == provider)
                    .toList();
            if (providerAccounts.isEmpty()) {
                healthList.add(new CloudHealth(provider, 0.0, 0, 0, 0, "NOT_CONNECTED", "NONE",
                        "No account configured"));
                continue;
            }
            boolean anyDisconnected = providerAccounts.stream()
                    .anyMatch(a -> "DISCONNECTED".equalsIgnoreCase(a.getStatus()));
            List<CloudResource> resources = resourceRepository.findByProviderOrderByNameAsc(provider);
            int total = resources.size();
            int healthy = (int) resources.stream().filter(r -> "HEALTHY".equalsIgnoreCase(r.getStatus())).count();
            int degraded = total - healthy;
            double score = total == 0 ? (anyDisconnected ? 0.0 : 100.0)
                    : Math.round((healthy * 100.0 / total) * 10.0) / 10.0;
            String dataSource = providerAccounts.stream().anyMatch(a -> "LIVE_API".equalsIgnoreCase(a.getAuthMode()))
                    ? "LIVE_API" : "DEMO_SIMULATED";
            String status = anyDisconnected ? "DISCONNECTED" : (degraded > 0 ? "DEGRADED" : "HEALTHY");
            String msg = anyDisconnected
                    ? providerAccounts.stream().map(CloudAccount::getLastError).filter(Objects::nonNull).findFirst()
                            .orElse("Provider sync failed")
                    : ("LIVE_API".equals(dataSource) ? "Live cloud telemetry active" : "Demo preview telemetry");
            healthList.add(new CloudHealth(provider, score, total, healthy, degraded, status, dataSource, msg));
        }
        return healthList;
    }

    public void syncSingleAccountSafely(CloudAccount account) {
        try {
            CloudAdapter adapter = getAdapter(account.getProvider());
            List<DiscoveredResource> discovered = adapter.discoverResources(account);
            for (DiscoveredResource item : discovered) {
                CloudResource entity = resourceRepository
                        .findByAccountIdAndResourceId(account.getId(), item.resourceId())
                        .orElseGet(CloudResource::new);
                entity.setAccountId(account.getId());
                entity.setProvider(item.provider());
                entity.setResourceId(item.resourceId());
                entity.setName(item.name());
                entity.setResourceType(item.resourceType());
                entity.setCategory(item.category());
                entity.setRegion(item.region());
                entity.setStatus(item.status());
                entity.setInstanceSize(item.instanceSize());
                entity.setMonthlyCostEstimate(item.monthlyCostEstimate());
                entity.setUptimePercent(item.uptimePercent());
                entity.setDataSource(item.dataSource());
                entity.setTagsJson(writeJsonSafe(item.tags()));
                entity.setLastSeenAt(Instant.now());
                resourceRepository.save(entity);
            }
            account.setStatus("CONNECTED");
            account.setLastError(null);
            account.setLastSyncedAt(Instant.now());
            accountRepository.save(account);
        } catch (Exception ex) {
            log.warn("Isolated failure syncing {} account {}: {}",
                    account.getProvider(), account.getAccountName(), ex.getMessage());
            account.setStatus("DISCONNECTED");
            account.setLastError(ex.getMessage());
            accountRepository.save(account);
        }
    }

    private String buildSafeCredentialReference(ConnectCloudAccountRequest req, String authMode) {
        if (req.secretReference() != null && !req.secretReference().isBlank()) {
            return req.secretReference().trim();
        }
        if ("DEMO_SIMULATED".equals(authMode)) {
            return "demo://" + req.provider().name().toLowerCase(Locale.ROOT) + "/" + req.externalAccountId();
        }
        return switch (req.provider()) {
            case AWS -> "aws-sts://" + encryptionService.maskSecret(req.awsAccessKeyId());
            case AZURE -> "azure-sp://" + encryptionService.maskSecret(req.azureClientId());
            case GCP -> "gcp-sa://" + req.externalAccountId();
        };
    }

    private String encryptCredentialsPayload(ConnectCloudAccountRequest req, String authMode) {
        if (!"LIVE_API".equals(authMode)) {
            return "";
        }
        Map<String, String> payload = new HashMap<>();
        if (req.region() != null) payload.put("region", req.region());
        if (req.awsAccessKeyId() != null) payload.put("awsAccessKeyId", req.awsAccessKeyId().trim());
        if (req.awsSecretAccessKey() != null) payload.put("awsSecretAccessKey", req.awsSecretAccessKey().trim());
        if (req.azureTenantId() != null) payload.put("azureTenantId", req.azureTenantId().trim());
        if (req.azureClientId() != null) payload.put("azureClientId", req.azureClientId().trim());
        if (req.azureClientSecret() != null) payload.put("azureClientSecret", req.azureClientSecret().trim());
        if (req.gcpServiceAccountJson() != null) payload.put("gcpServiceAccountJson", req.gcpServiceAccountJson());
        return encryptionService.encrypt(writeJsonSafe(payload));
    }

    private String defaultRegionFor(CloudProvider provider) {
        return switch (provider) {
            case AWS -> "us-east-1";
            case AZURE -> "eastus";
            case GCP -> "us-central1";
        };
    }

    private CloudAccountSummary toSummary(CloudAccount account) {
        List<String> regions = regionRepository.findByCloudAccountId(account.getId()).stream()
                .map(CloudRegion::getRegionName)
                .toList();
        long count = resourceRepository.countByAccountId(account.getId());
        return new CloudAccountSummary(
                account.getId(),
                account.getProvider(),
                account.getAccountName(),
                account.getExternalAccountId(),
                account.getCredentialReference(),
                account.getAuthMode(),
                account.getStatus(),
                account.getLastError(),
                regions,
                count,
                account.getLastSyncedAt(),
                account.getCreatedAt()
        );
    }

    private String writeJsonSafe(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj != null ? obj : Map.of());
        } catch (Exception e) {
            return "{}";
        }
    }
}
