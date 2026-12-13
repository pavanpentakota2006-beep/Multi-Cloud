package com.cloudpulse.ai;

import com.cloudpulse.ai.dto.AiDtos.*;
import com.cloudpulse.alerts.Alert;
import com.cloudpulse.alerts.AlertService;
import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.costs.CostService;
import com.cloudpulse.costs.dto.CostDtos.CostForecastResponse;
import com.cloudpulse.costs.dto.CostDtos.CostSummaryResponse;
import com.cloudpulse.monitoring.MonitoringService;
import com.cloudpulse.monitoring.dto.MonitoringDtos.InfrastructureHealthSummary;
import com.cloudpulse.monitoring.dto.MonitoringDtos.MetricPoint;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.SecurityFindingService;
import com.cloudpulse.security.SecurityFindingService.SecuritySummaryResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class AiService {

    private static final String SYSTEM_PROMPT = """
            You are CloudPulse AI Infrastructure Copilot.
            Strict operational rules:
            1. ONLY cite metrics, resources, alerts, costs, and security findings present in the provided JSON context. NEVER invent or extrapolate numbers not in the context.
            2. Clearly explain the observed evidence behind every recommendation.
            3. Present hypotheses as advisory diagnostics, NEVER as verified root causes without logs/traces confirming them.
            4. Recommendations are strictly advisory; do not instruct autonomous termination or destructive production mutations without human approval.
            """;

    private final AiInsightRepository insightRepository;
    private final AnomalyDetectionEngine anomalyEngine;
    private final GeminiClient geminiClient;
    private final MonitoringService monitoringService;
    private final CostService costService;
    private final AlertService alertService;
    private final SecurityFindingService securityFindingService;
    private final ApplicationEventPublisher eventPublisher;

    public AiService(
            AiInsightRepository insightRepository,
            AnomalyDetectionEngine anomalyEngine,
            GeminiClient geminiClient,
            MonitoringService monitoringService,
            CostService costService,
            AlertService alertService,
            SecurityFindingService securityFindingService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.insightRepository = insightRepository;
        this.anomalyEngine = anomalyEngine;
        this.geminiClient = geminiClient;
        this.monitoringService = monitoringService;
        this.costService = costService;
        this.alertService = alertService;
        this.securityFindingService = securityFindingService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<AiInsight> listInsights(Long organizationId, CloudProvider provider) {
        return insightRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId).stream()
                .filter(i -> provider == null || i.getProvider() == provider)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnomalyFinding> detectAnomalies(CloudProvider provider) {
        return anomalyEngine.detectAnomalies().stream()
                .filter(a -> provider == null || a.provider() == provider)
                .toList();
    }

    @Transactional
    public List<AiInsight> generateInsights(CustomUserDetails actor) {
        List<AnomalyFinding> anomalies = anomalyEngine.detectAnomalies();
        CostSummaryResponse costs = costService.getSummary(actor.getOrganizationId(), null, 30);
        SecuritySummaryResponse security = securityFindingService.getSummary(actor.getOrganizationId(), null, null);

        List<AiInsight> generated = new ArrayList<>();

        for (AnomalyFinding anomaly : anomalies.stream().limit(3).toList()) {
            AiInsight insight = new AiInsight();
            insight.setOrganizationId(actor.getOrganizationId());
            insight.setProvider(anomaly.provider());
            insight.setResourceId(anomaly.resourceId());
            insight.setCategory("PERFORMANCE_ANOMALY");
            insight.setTitle("Elevated " + anomaly.metric() + " on " + anomaly.resourceName());
            insight.setObservation(anomaly.summary());
            insight.setRecommendation(String.join(" | ", anomaly.recommendations()));
            insight.setEvidence("Observed=" + anomaly.observedValue() + ", Baseline=" + anomaly.baselineRange()
                    + ", Z-score=" + anomaly.zScore() + ", IsolationScore=" + anomaly.isolationScore());
            insight.setConfidence(Math.min(0.96, Math.max(0.65, anomaly.isolationScore())));
            insight.setPriority("HIGH".equals(anomaly.severity()) ? "HIGH" : "MEDIUM");
            insight.setAdvisoryOnly(true);
            generated.add(insightRepository.save(insight));
        }

        if (!costs.idleOptimizations().isEmpty()) {
            var topIdle = costs.idleOptimizations().get(0);
            AiInsight costInsight = new AiInsight();
            costInsight.setOrganizationId(actor.getOrganizationId());
            costInsight.setProvider(topIdle.provider());
            costInsight.setResourceId(topIdle.resourceId());
            costInsight.setCategory("FINOPS_OPTIMIZATION");
            costInsight.setTitle("Underutilized compute capacity on " + topIdle.resourceName());
            costInsight.setObservation("Observed CPU at " + topIdle.avgCpu() + "% with estimated monthly spend $"
                    + topIdle.currentMonthlyCost() + ".");
            costInsight.setRecommendation(topIdle.recommendation() + " Estimated monthly savings: $"
                    + topIdle.estimatedMonthlySavings() + ".");
            costInsight.setEvidence("Total 30d savings opportunity across " + costs.idleOptimizations().size()
                    + " idle candidates: $" + costs.totalPotentialSavings() + "/mo.");
            costInsight.setConfidence(0.89);
            costInsight.setPriority("MEDIUM");
            costInsight.setAdvisoryOnly(true);
            generated.add(insightRepository.save(costInsight));
        }

        if (security.criticalCount() > 0 || security.highCount() > 0) {
            AiInsight secInsight = new AiInsight();
            secInsight.setOrganizationId(actor.getOrganizationId());
            secInsight.setProvider(null);
            secInsight.setCategory("SECURITY_POSTURE");
            secInsight.setTitle("Prioritize remediation of " + security.criticalCount() + " critical security findings");
            secInsight.setObservation("Security posture score is " + security.securityScore() + "/100 with "
                    + security.openFindings() + " open configuration findings.");
            secInsight.setRecommendation("Review public storage exposure and wildcard IAM policies in Security Center before approving remediation changes.");
            secInsight.setEvidence("Open findings by cloud: " + security.findingsByProvider());
            secInsight.setConfidence(0.93);
            secInsight.setPriority("HIGH");
            secInsight.setAdvisoryOnly(true);
            generated.add(insightRepository.save(secInsight));
        }

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "AI_INSIGHTS_GENERATED", "AI_INSIGHT",
                "org-" + actor.getOrganizationId(),
                "Generated " + generated.size() + " grounded advisory insights"
        ));

        return listInsights(actor.getOrganizationId(), null);
    }

    @Transactional(readOnly = true)
    public AiChatResponse chat(AiChatRequest request, CustomUserDetails actor) {
        InfrastructureHealthSummary health = monitoringService.getInfrastructureHealth(request.providerFilter());
        List<MetricPoint> latestMetrics = monitoringService.getLatestMetrics(request.providerFilter(), null);
        List<Alert> activeAlerts = alertService.listAlerts(request.providerFilter(), "OPEN", null);
        CostSummaryResponse costs = costService.getSummary(actor.getOrganizationId(), request.providerFilter(), 30);
        CostForecastResponse forecast = costService.getForecast(request.providerFilter(), 30);
        SecuritySummaryResponse security = securityFindingService.getSummary(actor.getOrganizationId(), request.providerFilter(), null);
        List<AnomalyFinding> anomalies = detectAnomalies(request.providerFilter());

        String contextSnapshot = buildGroundedContext(health, latestMetrics, activeAlerts, costs, forecast, security, anomalies);

        Optional<String> geminiText = geminiClient.generateGroundedResponse(
                SYSTEM_PROMPT,
                "Observed Telemetry Context:\n" + contextSnapshot + "\n\nUser Question: " + request.question()
        );

        List<String> citations = new ArrayList<>();
        citations.add("Infrastructure Health: " + health.healthyResources() + "/" + health.totalResources()
                + " healthy, avg CPU=" + formatNullable(health.cpuUsage(), "%")
                + ", avg Memory=" + formatNullable(health.memoryUsage(), "%"));
        citations.add("Active Open Alerts: " + activeAlerts.size() + " | Statistical Anomalies: " + anomalies.size());
        citations.add("30-Day Spend: $" + costs.totalMonthlySpend() + " | Forecast Next 30d: $" + forecast.projectedNext30Days());
        citations.add("Security Score: " + security.securityScore() + "/100 (" + security.openFindings() + " open findings)");

        if (geminiText.isPresent()) {
            return new AiChatResponse(
                    geminiText.get(),
                    "GEMINI_API_LIVE",
                    true,
                    citations,
                    buildRecommendations(anomalies, costs, activeAlerts),
                    Instant.now()
            );
        }

        String deterministicAnswer = synthesizeGroundedAnswer(
                request.question(), health, latestMetrics, activeAlerts, costs, forecast, security, anomalies);
        return new AiChatResponse(
                deterministicAnswer,
                "STATISTICAL_ADVISORY_FALLBACK",
                true,
                citations,
                buildRecommendations(anomalies, costs, activeAlerts),
                Instant.now()
        );
    }

    private String synthesizeGroundedAnswer(
            String question,
            InfrastructureHealthSummary health,
            List<MetricPoint> latestMetrics,
            List<Alert> activeAlerts,
            CostSummaryResponse costs,
            CostForecastResponse forecast,
            SecuritySummaryResponse security,
            List<AnomalyFinding> anomalies
    ) {
        String q = question.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        sb.append("[Advisory Synthesis — Grounded in Observed Telemetry]\n\n");

        if (q.contains("cost") || q.contains("spend") || q.contains("predict") || q.contains("budget") || q.contains("underutilized") || q.contains("idle")) {
            String topProvider = costs.spendByProvider().entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey() + " ($" + e.getValue() + ")")
                    .orElse("N/A");
            sb.append("• Highest Spending Cloud (30d): ").append(topProvider)
                    .append(" out of $").append(costs.totalMonthlySpend()).append(" total.\n");
            sb.append("• Next 30-Day Forecast: $").append(forecast.projectedNext30Days())
                    .append(" (trend: ").append(forecast.trendDirection()).append(", slope $")
                    .append(forecast.dailyGrowthSlope()).append("/day).\n");
            if (!costs.idleOptimizations().isEmpty()) {
                sb.append("• Underutilized Resources Identified (").append(costs.idleOptimizations().size()).append("):\n");
                costs.idleOptimizations().forEach(opt -> sb.append("  - ")
                        .append(opt.resourceName()).append(" (").append(opt.provider()).append("): CPU=")
                        .append(opt.avgCpu()).append("%, est. savings $").append(opt.estimatedMonthlySavings()).append("/mo\n"));
            }
        } else if (q.contains("security") || q.contains("iam") || q.contains("public") || q.contains("risk")) {
            sb.append("• Security Posture Score: ").append(security.securityScore()).append("/100 with ")
                    .append(security.openFindings()).append(" open findings (")
                    .append(security.criticalCount()).append(" critical, ").append(security.highCount()).append(" high).\n");
            security.findings().stream().limit(3).forEach(f -> sb.append("  - [").append(f.getSeverity()).append("] ")
                    .append(f.getTitle()).append(" on ").append(f.getResourceId()).append(" — ")
                    .append(f.getRemediation()).append("\n"));
        } else if (q.contains("alert") || q.contains("cpu") || q.contains("why") || q.contains("spike") || q.contains("attention") || q.contains("performance")) {
            sb.append("• Fleet Status: ").append(health.healthyResources()).append("/").append(health.totalResources())
                    .append(" healthy, ").append(health.criticalResources()).append(" critical, ")
                    .append(health.warningResources()).append(" warning. Avg CPU=")
                    .append(formatNullable(health.cpuUsage(), "%")).append(".\n");
            if (!anomalies.isEmpty()) {
                AnomalyFinding top = anomalies.get(0);
                sb.append("• Primary Statistical Anomaly: ").append(top.resourceName()).append(" (").append(top.provider())
                        .append(") — ").append(top.summary()).append("\n");
            }
            if (!activeAlerts.isEmpty()) {
                sb.append("• Active Alerts (").append(activeAlerts.size()).append("):\n");
                activeAlerts.stream().limit(4).forEach(a -> sb.append("  - [").append(a.getSeverity()).append("] ")
                        .append(a.getMessage()).append(" (seen ").append(a.getOccurrenceCount()).append("x)\n"));
            }
        } else {
            sb.append("• Overview: ").append(health.totalResources()).append(" monitored resources across ")
                    .append(health.connectedProviders()).append(" providers. ")
                    .append("Avg CPU=").append(formatNullable(health.cpuUsage(), "%"))
                    .append(", Memory=").append(formatNullable(health.memoryUsage(), "%"))
                    .append(", 30d Spend=$").append(costs.totalMonthlySpend())
                    .append(", Security Score=").append(security.securityScore()).append("/100.\n");
            sb.append("• Open Alerts: ").append(activeAlerts.size())
                    .append(" | Detected Anomalies: ").append(anomalies.size())
                    .append(" | Potential Monthly Savings: $").append(costs.totalPotentialSavings()).append(".\n");
        }

        sb.append("\nNote: Diagnostic correlations are advisory based on current telemetry; verify application logs before executing changes.");
        return sb.toString();
    }

    private List<String> buildRecommendations(
            List<AnomalyFinding> anomalies,
            CostSummaryResponse costs,
            List<Alert> activeAlerts
    ) {
        List<String> recs = new ArrayList<>();
        if (!anomalies.isEmpty()) {
            recs.addAll(anomalies.get(0).recommendations().stream().limit(2).toList());
        }
        if (!costs.idleOptimizations().isEmpty()) {
            recs.add("Review idle candidate " + costs.idleOptimizations().get(0).resourceName()
                    + " for potential $" + costs.idleOptimizations().get(0).estimatedMonthlySavings() + "/mo savings.");
        }
        if (!activeAlerts.isEmpty()) {
            recs.add("Acknowledge and triage " + activeAlerts.size() + " active alerts in Alert Center.");
        }
        if (recs.isEmpty()) {
            recs.add("Continue monitoring multi-cloud baselines; no critical anomalies detected.");
        }
        return recs;
    }

    private String buildGroundedContext(
            InfrastructureHealthSummary health,
            List<MetricPoint> latestMetrics,
            List<Alert> activeAlerts,
            CostSummaryResponse costs,
            CostForecastResponse forecast,
            SecuritySummaryResponse security,
            List<AnomalyFinding> anomalies
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("Health: total=").append(health.totalResources())
                .append(", healthy=").append(health.healthyResources())
                .append(", critical=").append(health.criticalResources())
                .append(", avgCpu=").append(health.cpuUsage())
                .append(", avgMem=").append(health.memoryUsage()).append("\n");
        sb.append("Costs(30d): total=$").append(costs.totalMonthlySpend())
                .append(", byProvider=").append(costs.spendByProvider())
                .append(", forecast30d=$").append(forecast.projectedNext30Days())
                .append(", potentialSavings=$").append(costs.totalPotentialSavings()).append("\n");
        sb.append("Anomalies: ").append(anomalies.stream().limit(5).toList()).append("\n");
        sb.append("ActiveAlerts: ").append(activeAlerts.stream().limit(5).map(Alert::getMessage).toList()).append("\n");
        sb.append("SecurityScore: ").append(security.securityScore()).append("/100, open=")
                .append(security.openFindings()).append("\n");
        sb.append("SampleMetrics: ").append(latestMetrics.stream().limit(6).toList());
        return sb.toString();
    }

    private String formatNullable(Double val, String suffix) {
        return val != null ? val + suffix : "N/A";
    }
}
