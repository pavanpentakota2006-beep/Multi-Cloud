package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.monitoring.dto.MonitoringDtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final MetricsCollector metricsCollector;
    private final boolean demoMode;

    public MonitoringController(
            MonitoringService monitoringService,
            MetricsCollector metricsCollector,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.monitoringService = monitoringService;
        this.metricsCollector = metricsCollector;
        this.demoMode = demoMode;
    }

    @GetMapping("/metrics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> fetchMetrics(
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(required = false) String resourceId,
            @RequestParam(defaultValue = "24") int hours
    ) {
        List<MetricPoint> latest = monitoringService.getLatestMetrics(provider, resourceId);
        List<TimeSeriesBucket> history = monitoringService.getTimeSeries(provider, resourceId, hours);
        return ResponseEntity.ok(ApiResponse.ok(
                "Infrastructure metrics retrieved",
                Map.of("latest", latest, "history", history),
                demoMode
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<InfrastructureHealthSummary>> health(
            @RequestParam(required = false) CloudProvider provider
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Infrastructure health summary retrieved",
                monitoringService.getInfrastructureHealth(provider),
                demoMode
        ));
    }

    @GetMapping("/sla")
    public ResponseEntity<ApiResponse<List<SlaReportItem>>> sla(
            @RequestParam(required = false) CloudProvider provider
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "SLA compliance report retrieved",
                monitoringService.getSlaReport(provider),
                demoMode
        ));
    }

    @PostMapping("/collect")
    public ResponseEntity<ApiResponse<List<MetricPoint>>> triggerCollection() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Real-time telemetry snapshot collected",
                metricsCollector.collectAllAndBroadcast(),
                demoMode
        ));
    }
}
