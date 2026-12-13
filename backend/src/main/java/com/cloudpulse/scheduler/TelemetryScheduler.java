package com.cloudpulse.scheduler;

import com.cloudpulse.monitoring.MetricsCollector;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "cloudpulse.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class TelemetryScheduler {

    private final MetricsCollector metricsCollector;

    public TelemetryScheduler(MetricsCollector metricsCollector) {
        this.metricsCollector = metricsCollector;
    }

    @Scheduled(fixedDelayString = "${cloudpulse.scheduler.metrics-interval-ms:15000}", initialDelay = 12000)
    public void collectMetricsTick() {
        metricsCollector.collectAllAndBroadcast();
    }
}
