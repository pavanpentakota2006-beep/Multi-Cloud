package com.cloudpulse.alerts;

import com.cloudpulse.alerts.dto.AlertDtos.CreateAlertRuleRequest;
import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.exception.BadRequestException;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import com.cloudpulse.monitoring.MetricIngestedEvent;
import com.cloudpulse.notifications.NotificationService;
import com.cloudpulse.security.CustomUserDetails;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class AlertService {

    private static final Set<String> VALID_METRICS = Set.of("CPU", "MEMORY", "DISK", "NETWORK_IN", "LATENCY");
    private static final Set<String> VALID_OPERATORS = Set.of(">", ">=", "<", "<=");
    private static final Set<String> VALID_SEVERITIES = Set.of("CRITICAL", "WARNING", "INFO");

    private final AlertRepository alertRepository;
    private final AlertRuleRepository ruleRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;

    public AlertService(
            AlertRepository alertRepository,
            AlertRuleRepository ruleRepository,
            NotificationService notificationService,
            ApplicationEventPublisher eventPublisher,
            MeterRegistry meterRegistry
    ) {
        this.alertRepository = alertRepository;
        this.ruleRepository = ruleRepository;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;

        Gauge.builder("cloudpulse.alerts.active", alertRepository,
                        repo -> repo.countByStatusIn(List.of("OPEN", "ACKNOWLEDGED")))
                .description("Currently open or acknowledged infrastructure alerts")
                .register(meterRegistry);
    }

    @Transactional(readOnly = true)
    public List<Alert> listAlerts(CloudProvider provider, String status, String severity) {
        List<Alert> base = provider != null
                ? alertRepository.findByProviderOrderByLastSeenAtDesc(provider)
                : alertRepository.findAllByOrderByLastSeenAtDesc();
        return base.stream()
                .filter(a -> status == null || status.isBlank() || a.getStatus().equalsIgnoreCase(status.trim()))
                .filter(a -> severity == null || severity.isBlank() || a.getSeverity().equalsIgnoreCase(severity.trim()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertRule> listRules(Long organizationId) {
        return ruleRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
    }

    @Transactional
    public AlertRule createRule(CreateAlertRuleRequest request, CustomUserDetails actor) {
        String metric = request.metric().trim().toUpperCase(Locale.ROOT);
        String operator = request.operator().trim();
        String severity = request.severity().trim().toUpperCase(Locale.ROOT);

        if (!VALID_METRICS.contains(metric)) {
            throw new BadRequestException("Unsupported metric: " + metric + ". Allowed: " + VALID_METRICS);
        }
        if (!VALID_OPERATORS.contains(operator)) {
            throw new BadRequestException("Unsupported operator: " + operator + ". Allowed: " + VALID_OPERATORS);
        }
        if (!VALID_SEVERITIES.contains(severity)) {
            throw new BadRequestException("Unsupported severity: " + severity + ". Allowed: " + VALID_SEVERITIES);
        }

        AlertRule rule = new AlertRule();
        rule.setOrganizationId(actor.getOrganizationId());
        rule.setName(request.name().trim());
        rule.setProvider(request.provider());
        rule.setMetric(metric);
        rule.setOperator(operator);
        rule.setThreshold(request.threshold());
        rule.setSeverity(severity);
        rule.setNotifyEmail(request.notifyEmail());
        rule.setCreatedBy(actor.getEmail());
        AlertRule saved = ruleRepository.save(rule);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "ALERT_RULE_CREATED", "ALERT_RULE",
                String.valueOf(saved.getId()),
                "Rule '" + saved.getName() + "': " + metric + " " + operator + " " + saved.getThreshold()
        ));
        return saved;
    }

    @Transactional
    public void deleteRule(Long ruleId, CustomUserDetails actor) {
        AlertRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert rule not found: " + ruleId));
        ruleRepository.delete(rule);
        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "ALERT_RULE_DELETED", "ALERT_RULE",
                String.valueOf(ruleId), "Deleted rule '" + rule.getName() + "'"
        ));
    }

    @Transactional
    public Alert acknowledgeAlert(Long alertId, CustomUserDetails actor) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + alertId));
        if (!"RESOLVED".equalsIgnoreCase(alert.getStatus())) {
            alert.setStatus("ACKNOWLEDGED");
            alert.setAcknowledgedBy(actor.getEmail());
            alert.setAcknowledgedAt(Instant.now());
        }
        Alert saved = alertRepository.save(alert);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "ALERT_ACKNOWLEDGED", "ALERT",
                String.valueOf(alertId), "Acknowledged alert for " + alert.getResourceId()
        ));
        return saved;
    }

    @Transactional
    public Alert resolveAlert(Long alertId, CustomUserDetails actor) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + alertId));
        alert.setStatus("RESOLVED");
        alert.setResolvedAt(Instant.now());
        Alert saved = alertRepository.save(alert);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "ALERT_RESOLVED", "ALERT",
                String.valueOf(alertId), "Resolved alert for " + alert.getResourceId()
        ));
        return saved;
    }

    @EventListener
    @Transactional
    public void onMetricIngested(MetricIngestedEvent event) {
        List<AlertRule> rules = ruleRepository.findByEnabledTrue();
        for (AlertRule rule : rules) {
            if (rule.getProvider() != null && rule.getProvider() != event.provider()) {
                continue;
            }
            Double observed = extractMetric(event, rule.getMetric());
            if (observed == null) {
                continue;
            }
            if (matches(observed, rule.getOperator(), rule.getThreshold())) {
                triggerOrDeduplicateAlert(rule, event, observed);
            }
        }
    }

    public Alert triggerOrDeduplicateAlert(AlertRule rule, MetricIngestedEvent event, double observed) {
        String dedupKey = rule.getId() + ":" + event.resourceId();
        Optional<Alert> existingOpt = alertRepository.findFirstByDedupKeyAndStatusIn(
                dedupKey, List.of("OPEN", "ACKNOWLEDGED"));

        String message = String.format("%s (%s): %s observed at %.2f (threshold %s %.2f)",
                event.resourceName(), event.provider(), rule.getMetric(), observed,
                rule.getOperator(), rule.getThreshold());

        if (existingOpt.isPresent()) {
            Alert existing = existingOpt.get();
            existing.setObservedValue(observed);
            existing.setMessage(message);
            existing.setOccurrenceCount(existing.getOccurrenceCount() + 1);
            existing.setLastSeenAt(Instant.now());
            return alertRepository.save(existing);
        }

        Alert created = new Alert();
        created.setRuleId(rule.getId());
        created.setResourceRefId(event.resourceRefId());
        created.setResourceId(event.resourceId());
        created.setResourceName(event.resourceName());
        created.setProvider(event.provider());
        created.setMetric(rule.getMetric());
        created.setObservedValue(observed);
        created.setThresholdValue(rule.getThreshold());
        created.setMessage(message);
        created.setSeverity(rule.getSeverity());
        created.setStatus("OPEN");
        created.setDedupKey(dedupKey);
        created.setOccurrenceCount(1);
        created.setFirstSeenAt(Instant.now());
        created.setLastSeenAt(Instant.now());
        Alert saved = alertRepository.save(created);

        notificationService.dispatch(
                null,
                rule.getSeverity() + " Alert: " + rule.getName(),
                message,
                rule.getSeverity(),
                rule.isNotifyEmail(),
                rule.getCreatedBy()
        );
        return saved;
    }

    private Double extractMetric(MetricIngestedEvent event, String metric) {
        return switch (metric.toUpperCase(Locale.ROOT)) {
            case "CPU" -> event.cpuUsage();
            case "MEMORY" -> event.memoryUsage();
            case "DISK" -> event.diskUsage();
            case "NETWORK_IN" -> event.networkInMbps();
            case "LATENCY" -> event.latencyMs();
            default -> null;
        };
    }

    private boolean matches(double observed, String operator, double threshold) {
        return switch (operator) {
            case ">" -> observed > threshold;
            case ">=" -> observed >= threshold;
            case "<" -> observed < threshold;
            case "<=" -> observed <= threshold;
            default -> false;
        };
    }
}
