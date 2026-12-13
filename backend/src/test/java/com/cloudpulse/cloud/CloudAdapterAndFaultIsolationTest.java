package com.cloudpulse.cloud;

import com.cloudpulse.cloud.aws.AwsCloudAdapter;
import com.cloudpulse.cloud.azure.AzureCloudAdapter;
import com.cloudpulse.cloud.dto.CloudDtos.ConnectCloudAccountRequest;
import com.cloudpulse.cloud.gcp.GcpCloudAdapter;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.CloudIntegrationException;
import com.cloudpulse.resources.CloudResourceRepository;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.auth.Role;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CloudAdapterAndFaultIsolationTest {

    private final EncryptionService encryptionService = new EncryptionService("test-encryption-key-2026-cloudpulse");
    private final CloudRetryExecutor retryExecutor = new CloudRetryExecutor();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void invalidCloudCredentialsAreRejectedSafely() {
        AwsCloudAdapter aws = new AwsCloudAdapter(encryptionService, retryExecutor, objectMapper);
        AzureCloudAdapter azure = new AzureCloudAdapter(encryptionService, retryExecutor, objectMapper);
        GcpCloudAdapter gcp = new GcpCloudAdapter(encryptionService, retryExecutor, objectMapper);

        ConnectCloudAccountRequest badAws = new ConnectCloudAccountRequest(
                CloudProvider.AWS, "Prod AWS", "123456789012", "LIVE_API", "us-east-1",
                null, "BADKEY", "short", null, null, null, null);
        assertThatThrownBy(() -> aws.validateCredentials(badAws))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid AWS Access Key ID");

        ConnectCloudAccountRequest badAzure = new ConnectCloudAccountRequest(
                CloudProvider.AZURE, "Prod Azure", "not-a-uuid", "LIVE_API", "eastus",
                null, null, null, "bad-tenant", "bad-client", "secret", null);
        assertThatThrownBy(() -> azure.validateCredentials(badAzure))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("UUID");

        ConnectCloudAccountRequest badGcp = new ConnectCloudAccountRequest(
                CloudProvider.GCP, "Prod GCP", "my-gcp-project", "LIVE_API", "us-central1",
                null, null, null, null, null, null, "{invalid-json");
        assertThatThrownBy(() -> gcp.validateCredentials(badGcp))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid GCP Service Account JSON");
    }

    @Test
    void retryExecutorRetriesTransientFailuresWithBackoff() {
        AtomicInteger attempts = new AtomicInteger(0);
        String result = retryExecutor.executeWithRetry("test-op", 3, 10L, () -> {
            if (attempts.incrementAndGet() < 3) {
                throw new RuntimeException("Transient 503");
            }
            return "recovered";
        });
        assertThat(result).isEqualTo("recovered");
        assertThat(attempts.get()).isEqualTo(3);

        assertThatThrownBy(() -> retryExecutor.executeWithRetry("always-fail", 2, 10L, () -> {
            throw new RuntimeException("Timeout");
        })).isInstanceOf(CloudIntegrationException.class);
    }

    @Test
    void disconnectedProviderDoesNotBreakOtherProviders() {
        CloudAdapter failingAws = mock(CloudAdapter.class);
        when(failingAws.getProvider()).thenReturn(CloudProvider.AWS);
        when(failingAws.discoverResources(any())).thenThrow(new CloudIntegrationException("AWS STS expired"));

        CloudAdapter healthyGcp = new GcpCloudAdapter(encryptionService, retryExecutor, objectMapper);

        CloudAccountRepository accountRepo = mock(CloudAccountRepository.class);
        CloudRegionRepository regionRepo = mock(CloudRegionRepository.class);
        CloudResourceRepository resourceRepo = mock(CloudResourceRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        CloudAccount awsAcc = new CloudAccount();
        awsAcc.setOrganizationId(1L);
        awsAcc.setProvider(CloudProvider.AWS);
        awsAcc.setAccountName("Broken AWS");
        awsAcc.setAuthMode("LIVE_API");

        CloudAccount gcpAcc = new CloudAccount();
        gcpAcc.setOrganizationId(1L);
        gcpAcc.setProvider(CloudProvider.GCP);
        gcpAcc.setAccountName("Healthy GCP");
        gcpAcc.setAuthMode("DEMO_SIMULATED");

        when(accountRepo.findByOrganizationIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(awsAcc, gcpAcc));
        when(resourceRepo.findByAccountIdAndResourceId(any(), any())).thenReturn(Optional.empty());

        CloudService service = new CloudService(
                List.of(failingAws, healthyGcp),
                accountRepo, regionRepo, resourceRepo,
                encryptionService, objectMapper, publisher, true
        );

        service.syncAllAccounts(1L);

        assertThat(awsAcc.getStatus()).isEqualTo("DISCONNECTED");
        assertThat(awsAcc.getLastError()).contains("AWS STS expired");
        assertThat(gcpAcc.getStatus()).isEqualTo("CONNECTED");
        assertThat(gcpAcc.getLastError()).isNull();
        verify(resourceRepo, atLeast(5)).save(any());
    }
}
