package com.cloudpulse.security;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.security.SecurityFindingService.SecuritySummaryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/security")
public class SecurityController {

    private final SecurityFindingService securityFindingService;
    private final boolean demoMode;

    public SecurityController(
            SecurityFindingService securityFindingService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.securityFindingService = securityFindingService;
        this.demoMode = demoMode;
    }

    @GetMapping("/findings")
    public ResponseEntity<ApiResponse<SecuritySummaryResponse>> findings(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(required = false) String severity
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Security posture and findings retrieved",
                securityFindingService.getSummary(principal.getOrganizationId(), provider, severity),
                demoMode
        ));
    }

    @PatchMapping("/findings/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST')")
    public ResponseEntity<ApiResponse<SecurityFinding>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        String status = body.getOrDefault("status", "RESOLVED");
        return ResponseEntity.ok(ApiResponse.ok(
                "Security finding status updated",
                securityFindingService.updateStatus(id, status, principal),
                demoMode
        ));
    }
}
