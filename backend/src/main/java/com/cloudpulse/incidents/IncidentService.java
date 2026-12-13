package com.cloudpulse.incidents;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import com.cloudpulse.incidents.dto.IncidentDtos.*;
import com.cloudpulse.security.CustomUserDetails;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public IncidentService(IncidentRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<Incident> listIncidents(Long organizationId, String status) {
        return repository.findByOrganizationIdOrderByCreatedAtDesc(organizationId).stream()
                .filter(i -> status == null || status.isBlank() || i.getStatus().equalsIgnoreCase(status.trim()))
                .toList();
    }

    @Transactional
    public Incident createIncident(CreateIncidentRequest request, CustomUserDetails actor) {
        Incident incident = new Incident();
        incident.setOrganizationId(actor.getOrganizationId());
        incident.setTitle(request.title().trim());
        incident.setDescription(request.description());
        incident.setPriority(request.priority().trim().toUpperCase(Locale.ROOT));
        incident.setStatus("OPEN");
        incident.setProvider(request.provider());
        incident.setResourceId(request.resourceId());
        incident.setAlertId(request.alertId());
        incident.setAssigneeId(request.assigneeId());
        incident.setCreatedBy(actor.getEmail());
        incident.setAiSummary("Advisory triage context: correlate recent telemetry spikes and deployment audit events for "
                + (request.resourceId() != null ? request.resourceId() : "affected cloud workload") + ".");
        Incident saved = repository.save(incident);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "INCIDENT_CREATED", "INCIDENT",
                String.valueOf(saved.getId()), "Created " + saved.getPriority() + " incident: " + saved.getTitle()
        ));
        return saved;
    }

    @Transactional
    public Incident updateIncident(Long id, UpdateIncidentRequest request, CustomUserDetails actor) {
        Incident incident = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + id));
        if (request.status() != null && !request.status().isBlank()) {
            String next = request.status().trim().toUpperCase(Locale.ROOT);
            incident.setStatus(next);
            if ("RESOLVED".equals(next)) {
                incident.setResolvedAt(Instant.now());
            }
        }
        if (request.priority() != null && !request.priority().isBlank()) {
            incident.setPriority(request.priority().trim().toUpperCase(Locale.ROOT));
        }
        if (request.assigneeId() != null) {
            incident.setAssigneeId(request.assigneeId());
        }
        if (request.description() != null) {
            incident.setDescription(request.description());
        }
        incident.setUpdatedAt(Instant.now());
        Incident saved = repository.save(incident);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "INCIDENT_UPDATED", "INCIDENT",
                String.valueOf(id), "Updated status=" + saved.getStatus() + ", priority=" + saved.getPriority()
        ));
        return saved;
    }
}
