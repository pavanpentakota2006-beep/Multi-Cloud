package com.cloudpulse.alerts;

import com.cloudpulse.alerts.dto.AlertDtos.CreateAlertRuleRequest;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;
    private final boolean demoMode;

    public AlertController(
            AlertService alertService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.alertService = alertService;
        this.demoMode = demoMode;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Alert>>> listAlerts(
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Alerts retrieved",
                alertService.listAlerts(provider, status, severity),
                demoMode
        ));
    }

    @GetMapping("/rules")
    public ResponseEntity<ApiResponse<List<AlertRule>>> listRules(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Alert rules retrieved",
                alertService.listRules(principal.getOrganizationId()),
                demoMode
        ));
    }

    @PostMapping("/rules")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<AlertRule>> createRule(
            @Valid @RequestBody CreateAlertRuleRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Alert rule created", alertService.createRule(request, principal), demoMode));
    }

    @DeleteMapping("/rules/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<Void>> deleteRule(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        alertService.deleteRule(id, principal);
        return ResponseEntity.ok(ApiResponse.ok("Alert rule deleted", null, demoMode));
    }

    @PatchMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS', 'SECURITY_ANALYST')")
    public ResponseEntity<ApiResponse<Alert>> acknowledge(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Alert acknowledged",
                alertService.acknowledgeAlert(id, principal),
                demoMode
        ));
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS', 'SECURITY_ANALYST')")
    public ResponseEntity<ApiResponse<Alert>> resolve(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Alert resolved",
                alertService.resolveAlert(id, principal),
                demoMode
        ));
    }
}
