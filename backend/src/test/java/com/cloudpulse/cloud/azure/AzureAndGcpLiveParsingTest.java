package com.cloudpulse.cloud.azure;

import com.cloudpulse.cloud.CloudAccount;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.cloud.CloudRetryExecutor;
import com.cloudpulse.cloud.dto.CloudDtos.CloudCostSample;
import com.cloudpulse.security.EncryptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AzureAndGcpLiveParsingTest {

    private final AzureCloudAdapter azureAdapter = new AzureCloudAdapter(
            new EncryptionService("test-key-azure-2026-cloudpulse"),
            new CloudRetryExecutor(),
            new ObjectMapper()
    );

    @Test
    void parsesLiveAzureCostManagementQueryPayload() {
        String sampleCostJson = """
                {
                  "properties": {
                    "rows": [
                      [142.85, 20261211, "Virtual Machines"],
                      [38.10, "2026-12-12", "Azure Monitor"],
                      [0.001, 20261212, "Negligible"]
                    ]
                  }
                }
                """;

        List<CloudCostSample> parsed = azureAdapter.parseAzureCostResponse(sampleCostJson);
        assertThat(parsed).hasSize(2);
        assertThat(parsed.get(0).provider()).isEqualTo(CloudProvider.AZURE);
        assertThat(parsed.get(0).serviceName()).isEqualTo("Virtual Machines");
        assertThat(parsed.get(0).amount()).isEqualTo(142.85);
        assertThat(parsed.get(0).billingDate()).isEqualTo(LocalDate.of(2026, 12, 11));
        assertThat(parsed.get(0).dataSource()).isEqualTo("LIVE_AZURE_API");
    }

    @Test
    void liveAzureFetchMetricsReturnsNullInsteadOfZeroWhenNoResourceUri() {
        CloudAccount liveAcc = new CloudAccount();
        liveAcc.setProvider(CloudProvider.AZURE);
        liveAcc.setAuthMode("LIVE_API");

        var snapshot = azureAdapter.fetchMetrics(liveAcc, "non-arm-id");
        assertThat(snapshot.cpuUsage()).isNull();
        assertThat(snapshot.memoryUsage()).isNull();
        assertThat(snapshot.dataSource()).isEqualTo("LIVE_AZURE_API");
    }
}
