package com.cloudpulse.audit;

public record AuditEvent(
        Long userId,
        String userEmail,
        String action,
        String targetType,
        String targetId,
        String details
) {}
