package com.cloudpulse.alerts.dto;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AlertDtos {

    private AlertDtos() {}

    public record CreateAlertRuleRequest(
            @NotBlank(message = "Rule name is required") String name,
            CloudProvider provider,
            @NotBlank(message = "Metric is required") String metric,
            @NotBlank(message = "Operator is required") String operator,
            @NotNull(message = "Threshold is required") Double threshold,
            @NotBlank(message = "Severity is required") String severity,
            boolean notifyEmail
    ) {}
}
