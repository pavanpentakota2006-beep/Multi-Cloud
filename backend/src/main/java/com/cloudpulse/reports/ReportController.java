package com.cloudpulse.reports;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.reports.ReportService.CreateScheduleRequest;
import com.cloudpulse.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;
    private final boolean demoMode;

    public ReportController(
            ReportService reportService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.reportService = reportService;
        this.demoMode = demoMode;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> overview(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Reports metadata retrieved",
                reportService.getReportsOverview(principal.getOrganizationId()),
                demoMode
        ));
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "EXECUTIVE_SUMMARY") String type,
            @RequestParam(required = false) CloudProvider provider,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        byte[] bytes = reportService.exportCsv(type, provider, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cloudpulse-" + type.toLowerCase() + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(defaultValue = "EXECUTIVE_SUMMARY") String type,
            @RequestParam(required = false) CloudProvider provider,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        byte[] bytes = reportService.exportPdf(type, provider, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cloudpulse-" + type.toLowerCase() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<ReportSchedule>> createSchedule(
            @Valid @RequestBody CreateScheduleRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report schedule created",
                        reportService.createSchedule(request, principal), demoMode));
    }
}
