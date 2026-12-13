package com.cloudpulse.costs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CostForecastIntegrationTest {

    @Autowired
    private CostService costService;

    @Test
    void generatesMultiCloudSummaryForecastAndIdleSavings() {
        var summary = costService.getSummary(1L, null, 30);
        assertThat(summary.totalMonthlySpend()).isGreaterThan(0.0);
        assertThat(summary.spendByProvider()).containsKeys("AWS", "AZURE", "GCP");
        assertThat(summary.idleOptimizations()).isNotEmpty();
        assertThat(summary.totalPotentialSavings()).isGreaterThan(0.0);

        var forecast = costService.getForecast(null, 14);
        assertThat(forecast.projectedNext30Days()).isGreaterThan(0.0);
        assertThat(forecast.points()).hasSizeGreaterThan(30);
    }
}
