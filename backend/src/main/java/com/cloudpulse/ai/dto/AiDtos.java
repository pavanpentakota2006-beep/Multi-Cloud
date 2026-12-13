package com.cloudpulse.ai.dto;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class AiDtos {

    private AiDtos() {}

    public record AnomalyFinding(
            String resourceId,
            String resourceName,
            CloudProvider provider,
            String metric,
            double observedValue,
            String baselineRange,
            double zScore,
            double isolationScore,
            String severity,
            String summary,
            List<String> recommendations,
            Instant detectedAt
    ) {}

    public record AiChatRequest(
            @NotBlank(message = "Question cannot be blank") String question,
            CloudProvider providerFilter
    ) {}

    public record AiChatResponse(
            String answer,
            String engineMode,
            boolean advisoryOnly,
            List<String> evidenceCitations,
            List<String> recommendedActions,
            Instant generatedAt
    ) {}
}
