package com.cloudpulse.cloud;

import jakarta.persistence.*;

@Entity
@Table(name = "cloud_regions")
public class CloudRegion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cloud_account_id", nullable = false)
    private Long cloudAccountId;

    @Column(name = "region_name", nullable = false, length = 100)
    private String regionName;

    @Column(name = "display_name", length = 150)
    private String displayName;

    @Column(nullable = false)
    private boolean active = true;

    public CloudRegion() {}

    public CloudRegion(Long cloudAccountId, String regionName, String displayName) {
        this.cloudAccountId = cloudAccountId;
        this.regionName = regionName;
        this.displayName = displayName;
        this.active = true;
    }

    public Long getId() { return id; }
    public Long getCloudAccountId() { return cloudAccountId; }
    public String getRegionName() { return regionName; }
    public String getDisplayName() { return displayName; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
