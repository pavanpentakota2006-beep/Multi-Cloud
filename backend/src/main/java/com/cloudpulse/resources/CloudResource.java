package com.cloudpulse.resources;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "cloud_resources")
public class CloudResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CloudProvider provider;

    @Column(name = "resource_id", nullable = false, length = 200)
    private String resourceId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "resource_type", nullable = false, length = 80)
    private String resourceType;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(name = "instance_size", length = 80)
    private String instanceSize;

    @Column(name = "monthly_cost_estimate")
    private Double monthlyCostEstimate;

    @Column(name = "uptime_percent")
    private Double uptimePercent;

    @Column(name = "data_source", nullable = false, length = 30)
    private String dataSource = "DEMO_SIMULATED";

    @Column(name = "tags_json", columnDefinition = "TEXT")
    private String tagsJson;

    @Column(name = "discovered_at", nullable = false)
    private Instant discoveredAt = Instant.now();

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt = Instant.now();

    public CloudResource() {}

    public Long getId() { return id; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getInstanceSize() { return instanceSize; }
    public void setInstanceSize(String instanceSize) { this.instanceSize = instanceSize; }
    public Double getMonthlyCostEstimate() { return monthlyCostEstimate; }
    public void setMonthlyCostEstimate(Double monthlyCostEstimate) { this.monthlyCostEstimate = monthlyCostEstimate; }
    public Double getUptimePercent() { return uptimePercent; }
    public void setUptimePercent(Double uptimePercent) { this.uptimePercent = uptimePercent; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public Instant getDiscoveredAt() { return discoveredAt; }
    public void setDiscoveredAt(Instant discoveredAt) { this.discoveredAt = discoveredAt; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
}
