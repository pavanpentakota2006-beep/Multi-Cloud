package com.cloudpulse.security;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SecurityFindingService {

    private final SecurityFindingRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public SecurityFindingService(SecurityFindingRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public record SecuritySummaryResponse(
            int securityScore,
            int openFindings,
            int criticalCount,
            int highCount,
            Map<String, Long> findingsByProvider,
            List<SecurityFinding> findings
    ) {}

    @Transactional(readOnly = true)
    public SecuritySummaryResponse getSummary(Long organizationId, CloudProvider provider, String severity) {
        List<SecurityFinding> all = repository.findByOrganizationIdOrderByDetectedAtDesc(organizationId);
        List<SecurityFinding> filtered = all.stream()
                .filter(f -> provider == null || f.getProvider() == provider)
                .filter(f -> severity == null || severity.isBlank() || f.getSeverity().equalsIgnoreCase(severity.trim()))
                .toList();

        int openPenalty = all.stream()
                .filter(f -> "OPEN".equalsIgnoreCase(f.getStatus()))
                .mapToInt(SecurityFinding::getRiskPoints)
                .sum();
        int score = Math.max(0, Math.min(100, 100 - openPenalty));
        int openCount = (int) all.stream().filter(f -> "OPEN".equalsIgnoreCase(f.getStatus())).count();
        int criticalCount = (int) all.stream().filter(f -> "OPEN".equalsIgnoreCase(f.getStatus()) && "CRITICAL".equalsIgnoreCase(f.getSeverity())).count();
        int highCount = (int) all.stream().filter(f -> "OPEN".equalsIgnoreCase(f.getStatus()) && "HIGH".equalsIgnoreCase(f.getSeverity())).count();

        Map<String, Long> byProvider = Map.of(
                "AWS", all.stream().filter(f -> f.getProvider() == CloudProvider.AWS && "OPEN".equalsIgnoreCase(f.getStatus())).count(),
                "AZURE", all.stream().filter(f -> f.getProvider() == CloudProvider.AZURE && "OPEN".equalsIgnoreCase(f.getStatus())).count(),
                "GCP", all.stream().filter(f -> f.getProvider() == CloudProvider.GCP && "OPEN".equalsIgnoreCase(f.getStatus())).count()
        );

        return new SecuritySummaryResponse(score, openCount, criticalCount, highCount, byProvider, filtered);
    }

    @Transactional
    public SecurityFinding updateStatus(Long id, String status, CustomUserDetails actor) {
        SecurityFinding finding = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Security finding not found: " + id));
        finding.setStatus(status.trim().toUpperCase(Locale.ROOT));
        SecurityFinding saved = repository.save(finding);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "SECURITY_FINDING_UPDATED", "SECURITY_FINDING",
                String.valueOf(id), "Updated status=" + saved.getStatus() + " for " + saved.getResourceId()
        ));
        return saved;
    }
}
