package com.cloudpulse.incidents.dto;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.validation.constraints.NotBlank;

public final class IncidentDtos {

    private IncidentDtos() {}

    public record CreateIncidentRequest(
            @NotBlank(message = "Incident title is required") String title,
            String description,
            @NotBlank(message = "Priority is required") String priority,
            CloudProvider provider,
            String resourceId,
            Long alertId,
            Long assigneeId
    ) {}

    public record UpdateIncidentRequest(
            String status,
            String priority,
            Long assigneeId,
            String description
    ) {}
}
