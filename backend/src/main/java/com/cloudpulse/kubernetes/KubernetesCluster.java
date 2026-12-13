package com.cloudpulse.kubernetes;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "kubernetes_clusters")
public class KubernetesCluster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CloudProvider provider;

    @Column(name = "cluster_name", nullable = false, length = 150)
    private String clusterName;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(name = "kubernetes_version", nullable = false, length = 40)
    private String kubernetesVersion;

    @Column(name = "node_count", nullable = false)
    private int nodeCount;

    @Column(name = "ready_nodes", nullable = false)
    private int readyNodes;

    @Column(name = "pod_count", nullable = false)
    private int podCount;

    @Column(name = "running_pods", nullable = false)
    private int runningPods;

    @Column(name = "deployment_count", nullable = false)
    private int deploymentCount;

    @Column(name = "cpu_utilization")
    private Double cpuUtilization;

    @Column(name = "memory_utilization")
    private Double memoryUtilization;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "data_source", nullable = false, length = 30)
    private String dataSource = "DEMO_SIMULATED";

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public KubernetesCluster() {}

    public Long getId() { return id; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public String getClusterName() { return clusterName; }
    public void setClusterName(String clusterName) { this.clusterName = clusterName; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getKubernetesVersion() { return kubernetesVersion; }
    public void setKubernetesVersion(String kubernetesVersion) { this.kubernetesVersion = kubernetesVersion; }
    public int getNodeCount() { return nodeCount; }
    public void setNodeCount(int nodeCount) { this.nodeCount = nodeCount; }
    public int getReadyNodes() { return readyNodes; }
    public void setReadyNodes(int readyNodes) { this.readyNodes = readyNodes; }
    public int getPodCount() { return podCount; }
    public void setPodCount(int podCount) { this.podCount = podCount; }
    public int getRunningPods() { return runningPods; }
    public void setRunningPods(int runningPods) { this.runningPods = runningPods; }
    public int getDeploymentCount() { return deploymentCount; }
    public void setDeploymentCount(int deploymentCount) { this.deploymentCount = deploymentCount; }
    public Double getCpuUtilization() { return cpuUtilization; }
    public void setCpuUtilization(Double cpuUtilization) { this.cpuUtilization = cpuUtilization; }
    public Double getMemoryUtilization() { return memoryUtilization; }
    public void setMemoryUtilization(Double memoryUtilization) { this.memoryUtilization = memoryUtilization; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Instant getUpdatedAt() { return updatedAt; }
}
