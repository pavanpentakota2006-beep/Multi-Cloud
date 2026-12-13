package com.cloudpulse.cloud;

import com.cloudpulse.cloud.dto.CloudDtos.*;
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
@RequestMapping("/api/v1/cloud")
public class CloudController {

    private final CloudService cloudService;
    private final boolean demoMode;

    public CloudController(
            CloudService cloudService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.cloudService = cloudService;
        this.demoMode = demoMode;
    }

    @GetMapping("/accounts")
    public ResponseEntity<ApiResponse<List<CloudAccountSummary>>> listAccounts(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud accounts retrieved",
                cloudService.listAccounts(principal.getOrganizationId()),
                demoMode
        ));
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<CloudAccountSummary>> connectAccount(
            @Valid @RequestBody ConnectCloudAccountRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        CloudAccountSummary summary = cloudService.connectAccount(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cloud account connected successfully", summary, demoMode));
    }

    @PostMapping("/accounts/{id}/sync")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<CloudAccountSummary>> syncAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud account synchronized",
                cloudService.syncAccount(id, principal),
                demoMode
        ));
    }

    @DeleteMapping("/accounts/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<Void>> disconnectAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        cloudService.disconnectAccount(id, principal);
        return ResponseEntity.ok(ApiResponse.ok("Cloud account disconnected", null, demoMode));
    }

    @GetMapping("/providers/health")
    public ResponseEntity<ApiResponse<List<CloudHealth>>> providersHealth(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Multi-cloud health status retrieved",
                cloudService.getProvidersHealth(principal.getOrganizationId()),
                demoMode
        ));
    }
}
