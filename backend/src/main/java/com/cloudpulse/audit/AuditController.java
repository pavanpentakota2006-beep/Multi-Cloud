package com.cloudpulse.audit;

import com.cloudpulse.common.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY_ANALYST', 'DEVOPS')")
    public ResponseEntity<ApiResponse<List<AuditLog>>> list(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Audit history retrieved", auditService.listRecent(action, q)));
    }
}
