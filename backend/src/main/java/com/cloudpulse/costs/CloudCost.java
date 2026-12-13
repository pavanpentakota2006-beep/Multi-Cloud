package com.cloudpulse.costs;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "cloud_costs")
public class CloudCost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CloudProvider provider;

    @Column(name = "service_name", nullable = false, length = 120)
    private String serviceName;

    @Column(length = 100)
    private String region;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false, length = 10)
    private String currency = "USD";

    @Column(name = "billing_date", nullable = false)
    private LocalDate billingDate;

    @Column(name = "data_source", nullable = false, length = 30)
    private String dataSource = "DEMO_SIMULATED";

    public CloudCost() {}

    public Long getId() { return id; }
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getBillingDate() { return billingDate; }
    public void setBillingDate(LocalDate billingDate) { this.billingDate = billingDate; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
