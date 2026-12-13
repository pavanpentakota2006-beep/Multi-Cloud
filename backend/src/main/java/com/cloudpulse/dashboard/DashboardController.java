package com.cloudpulse.dashboard;

import com.cloudpulse.ai.AiInsight;
import com.cloudpulse.ai.AiService;
import com.cloudpulse.alerts.Alert;
import com.cloudpulse.alerts.AlertService;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.cloud.CloudService;
import com.cloudpulse.cloud.dto.CloudDtos.CloudHealth;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.costs.CostService;
import com.cloudpulse.costs.dto.CostDtos.CostSummaryResponse;
import com.cloudpulse.monitoring.MonitoringService;
import com.cloudpulse.monitoring.dto.MonitoringDtos.InfrastructureHealthSummary;
import com.cloudpulse.monitoring.dto.MonitoringDtos.TimeSeriesBucket;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.SecurityFindingService;
import com.cloudpulse.security.SecurityFindingService.SecuritySummaryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final MonitoringService monitoringService;
    private final CloudService cloudService;
    private final CostService costService;
    private final AlertService alertService;
    private final SecurityFindingService securityFindingService;
    private final AiService aiService;
    private final boolean demoMode;

    public DashboardController(
            MonitoringService monitoringService,
            CloudService cloudService,
            CostService costService,
            AlertService alertService,
            SecurityFindingService securityFindingService,
            AiService aiService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.monitoringService = monitoringService;
        this.cloudService = cloudService;
        this.costService = costService;
        this.alertService = alertService;
        this.securityFindingService = securityFindingService;
        this.aiService = aiService;
        this.demoMode = demoMode;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> overview(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(defaultValue = "24") int hours
    ) {
        InfrastructureHealthSummary health = monitoringService.getInfrastructureHealth(provider);
        List<CloudHealth> providerHealth = cloudService.getProvidersHealth(principal.getOrganizationId());
        List<TimeSeriesBucket> timeSeries = monitoringService.getTimeSeries(provider, null, hours);
        CostSummaryResponse costs = costService.getSummary(principal.getOrganizationId(), provider, 30);
        List<Alert> activeAlerts = alertService.listAlerts(provider, "OPEN", null);
        SecuritySummaryResponse security = securityFindingService.getSummary(principal.getOrganizationId(), provider, null);
        List<AiInsight> insights = aiService.listInsights(principal.getOrganizationId(), provider);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("health", health);
        payload.put("providerHealth", providerHealth);
        payload.put("timeSeries", timeSeries);
        payload.put("monthlySpend", costs.totalMonthlySpend());
        payload.put("spendByProvider", costs.spendByProvider());
        payload.put("potentialSavings", costs.totalPotentialSavings());
        payload.put("activeAlertsCount", activeAlerts.size());
        payload.put("recentAlerts", activeAlerts.stream().limit(5).toList());
        payload.put("securityScore", security.securityScore());
        payload.put("openFindingsCount", security.openFindings());
        payload.put("topInsights", insights.stream().limit(4).toList());
        payload.put("demoMode", demoMode);

        return ResponseEntity.ok(ApiResponse.ok("Dashboard overview retrieved", payload, demoMode));
    }
}
