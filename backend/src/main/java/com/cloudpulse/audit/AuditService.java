package com.cloudpulse.audit;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @EventListener
    @Transactional
    public void handleAuditEvent(AuditEvent event) {
        AuditLog entry = new AuditLog();
        entry.setUserId(event.userId());
        entry.setUserEmail(event.userEmail());
        entry.setAction(event.action());
        entry.setTargetType(event.targetType());
        entry.setTargetId(event.targetId());
        entry.setDetails(event.details());
        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> listRecent(String action, String query) {
        return repository.findTop100ByOrderByCreatedAtDesc().stream()
                .filter(a -> action == null || action.isBlank() || a.getAction().equalsIgnoreCase(action.trim()))
                .filter(a -> {
                    if (query == null || query.isBlank()) return true;
                    String q = query.trim().toLowerCase(Locale.ROOT);
                    return (a.getUserEmail() != null && a.getUserEmail().toLowerCase(Locale.ROOT).contains(q))
                            || a.getAction().toLowerCase(Locale.ROOT).contains(q)
                            || (a.getDetails() != null && a.getDetails().toLowerCase(Locale.ROOT).contains(q));
                })
                .toList();
    }
}
