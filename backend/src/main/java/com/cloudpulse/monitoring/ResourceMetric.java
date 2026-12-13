package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "resource_metrics")
public class ResourceMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_ref_id", nullable = false)
    private Long resourceRefId;

    @Column(name = "resource_id", nullable = false, length = 200)
    private String resourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CloudProvider provider;

    @Column(name = "cpu_usage")
    private Double cpuUsage;

    @Column(name = "memory_usage")
    private Double memoryUsage;

    @Column(name = "disk_usage")
    private Double diskUsage;

    @Column(name = "network_in_mbps")
    private Double networkInMbps;

    @Column(name = "network_out_mbps")
    private Double networkOutMbps;

    @Column(name = "latency_ms")
    private Double latencyMs;

    @Column(name = "availability_percent")
    private Double availabilityPercent;

    @Column(name = "data_source", nullable = false, length = 30)
    private String dataSource = "DEMO_SIMULATED";

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public ResourceMetric() {}

    public Long getId() { return id; }
    public Long getResourceRefId() { return resourceRefId; }
    public void setResourceRefId(Long resourceRefId) { this.resourceRefId = resourceRefId; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public Double getCpuUsage() { return cpuUsage; }
    public void setCpuUsage(Double cpuUsage) { this.cpuUsage = cpuUsage; }
    public Double getMemoryUsage() { return memoryUsage; }
    public void setMemoryUsage(Double memoryUsage) { this.memoryUsage = memoryUsage; }
    public Double getDiskUsage() { return diskUsage; }
    public void setDiskUsage(Double diskUsage) { this.diskUsage = diskUsage; }
    public Double getNetworkInMbps() { return networkInMbps; }
    public void setNetworkInMbps(Double networkInMbps) { this.networkInMbps = networkInMbps; }
    public Double getNetworkOutMbps() { return networkOutMbps; }
    public void setNetworkOutMbps(Double networkOutMbps) { this.networkOutMbps = networkOutMbps; }
    public Double getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Double latencyMs) { this.latencyMs = latencyMs; }
    public Double getAvailabilityPercent() { return availabilityPercent; }
    public void setAvailabilityPercent(Double availabilityPercent) { this.availabilityPercent = availabilityPercent; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
