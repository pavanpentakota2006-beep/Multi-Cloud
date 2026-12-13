package com.cloudpulse.costs;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.costs.dto.CostDtos.*;
import com.cloudpulse.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/costs")
public class CostController {

    private final CostService costService;
    private final boolean demoMode;

    public CostController(
            CostService costService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.costService = costService;
        this.demoMode = demoMode;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<CostSummaryResponse>> summary(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(defaultValue = "30") int days
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud cost analytics retrieved",
                costService.getSummary(principal.getOrganizationId(), provider, days),
                demoMode
        ));
    }

    @GetMapping("/forecast")
    public ResponseEntity<ApiResponse<CostForecastResponse>> forecast(
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(defaultValue = "30") int days
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud spending forecast generated",
                costService.getForecast(provider, days),
                demoMode
        ));
    }

    @PostMapping("/budgets")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<Budget>> createBudget(
            @Valid @RequestBody CreateBudgetRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cloud budget created", costService.createBudget(request, principal), demoMode));
    }
}
