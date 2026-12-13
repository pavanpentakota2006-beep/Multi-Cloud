package com.cloudpulse.kubernetes;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.response.ApiResponse;
import com.cloudpulse.kubernetes.KubernetesService.ConnectLiveClusterRequest;
import com.cloudpulse.kubernetes.KubernetesService.KubernetesWorkload;
import com.cloudpulse.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/kubernetes")
public class KubernetesController {

    private final KubernetesService kubernetesService;
    private final boolean demoMode;

    public KubernetesController(
            KubernetesService kubernetesService,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.kubernetesService = kubernetesService;
        this.demoMode = demoMode;
    }

    @GetMapping("/clusters")
    public ResponseEntity<ApiResponse<List<KubernetesCluster>>> listClusters(
            @RequestParam(required = false) CloudProvider provider
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Kubernetes clusters retrieved",
                kubernetesService.listClusters(provider),
                demoMode
        ));
    }

    @GetMapping("/clusters/{id}/workloads")
    public ResponseEntity<ApiResponse<List<KubernetesWorkload>>> workloads(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cluster workloads retrieved",
                kubernetesService.getClusterWorkloads(id),
                demoMode
        ));
    }

    @PostMapping("/clusters/sync")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<List<KubernetesCluster>>> syncLiveClusters(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Kubernetes clusters synchronized",
                kubernetesService.syncLiveClusters(principal),
                demoMode
        ));
    }

    @PostMapping("/clusters/connect-live")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEVOPS')")
    public ResponseEntity<ApiResponse<KubernetesCluster>> connectLive(
            @RequestBody ConnectLiveClusterRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Live Kubernetes cluster connected",
                kubernetesService.connectLiveCluster(request, principal),
                demoMode
        ));
    }
}
