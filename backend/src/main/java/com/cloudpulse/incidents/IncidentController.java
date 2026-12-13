package com.cloudpulse.incidents;

import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.incidents.dto.IncidentDtos.*;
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
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final boolean demoMode;

    public IncidentController(
            IncidentService incidentService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.incidentService = incidentService;
        this.demoMode = demoMode;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Incident>>> list(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Incidents retrieved",
                incidentService.listIncidents(principal.getOrganizationId(), status),
                demoMode
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS', 'SECURITY_ANALYST')")
    public ResponseEntity<ApiResponse<Incident>> create(
            @Valid @RequestBody CreateIncidentRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Incident created", incidentService.createIncident(request, principal), demoMode));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS', 'SECURITY_ANALYST')")
    public ResponseEntity<ApiResponse<Incident>> update(
            @PathVariable Long id,
            @RequestBody UpdateIncidentRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Incident updated",
                incidentService.updateIncident(id, request, principal),
                demoMode
        ));
    }
}
