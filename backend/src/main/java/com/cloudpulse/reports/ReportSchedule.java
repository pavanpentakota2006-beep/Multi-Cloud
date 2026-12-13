package com.cloudpulse.reports;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "report_schedules")
public class ReportSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "report_type", nullable = false, length = 60)
    private String reportType;

    @Column(nullable = false, length = 20)
    private String format;

    @Column(nullable = false, length = 30)
    private String frequency;

    @Column(name = "recipient_email", nullable = false, length = 200)
    private String recipientEmail;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "last_generated_at")
    private Instant lastGeneratedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public ReportSchedule() {}

    public Long getId() { return id; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Instant getLastGeneratedAt() { return lastGeneratedAt; }
    public void setLastGeneratedAt(Instant lastGeneratedAt) { this.lastGeneratedAt = lastGeneratedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
