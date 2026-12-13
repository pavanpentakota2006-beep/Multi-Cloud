package com.cloudpulse.ai;

import com.cloudpulse.ai.dto.AiDtos.*;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiService aiService;
    private final boolean demoMode;

    public AiController(
            AiService aiService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.aiService = aiService;
        this.demoMode = demoMode;
    }

    @GetMapping("/insights")
    public ResponseEntity<ApiResponse<List<AiInsight>>> listInsights(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) CloudProvider provider
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI infrastructure insights retrieved",
                aiService.listInsights(principal.getOrganizationId(), provider),
                demoMode
        ));
    }

    @PostMapping("/insights")
    public ResponseEntity<ApiResponse<List<AiInsight>>> generateInsights(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI anomaly & optimization insights generated",
                aiService.generateInsights(principal),
                demoMode
        ));
    }

    @GetMapping("/anomalies")
    public ResponseEntity<ApiResponse<List<AnomalyFinding>>> anomalies(
            @RequestParam(required = false) CloudProvider provider
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Statistical anomaly scan completed",
                aiService.detectAnomalies(provider),
                demoMode
        ));
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<AiChatResponse>> chat(
            @Valid @RequestBody AiChatRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI Copilot advisory response generated",
                aiService.chat(request, principal),
                demoMode
        ));
    }
}
