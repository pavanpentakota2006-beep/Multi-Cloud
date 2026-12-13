package com.cloudpulse.resources;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cloud/resources")
public class ResourceController {

    private final ResourceService resourceService;
    private final boolean demoMode;

    public ResourceController(
            ResourceService resourceService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.resourceService = resourceService;
        this.demoMode = demoMode;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CloudResource>>> listResources(
            @RequestParam(required = false) CloudProvider provider,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud resources retrieved",
                resourceService.listResources(provider, category, status, q),
                demoMode
        ));
    }

    @GetMapping("/{resourceId}")
    public ResponseEntity<ApiResponse<CloudResource>> getResource(@PathVariable String resourceId) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cloud resource details retrieved",
                resourceService.getByResourceId(resourceId),
                demoMode
        ));
    }
}
