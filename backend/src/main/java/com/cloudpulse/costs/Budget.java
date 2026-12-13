package com.cloudpulse.costs;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "budgets")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CloudProvider provider;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false, length = 30)
    private String period = "MONTHLY";

    @Column(name = "alert_threshold_percent", nullable = false)
    private Double alertThresholdPercent = 80.0;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Budget() {}

    public Long getId() { return id; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }
    public Double getAlertThresholdPercent() { return alertThresholdPercent; }
    public void setAlertThresholdPercent(Double alertThresholdPercent) { this.alertThresholdPercent = alertThresholdPercent; }
    public Instant getCreatedAt() { return createdAt; }
}
