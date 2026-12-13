package com.cloudpulse.ai;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_insights")
public class AiInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CloudProvider provider;

    @Column(name = "resource_id", length = 200)
    private String resourceId;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 220)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String observation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String recommendation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String evidence;

    @Column(nullable = false)
    private Double confidence;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(name = "advisory_only", nullable = false)
    private boolean advisoryOnly = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public AiInsight() {}

    public Long getId() { return id; }
    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getObservation() { return observation; }
    public void setObservation(String observation) { this.observation = observation; }
    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public boolean isAdvisoryOnly() { return advisoryOnly; }
    public void setAdvisoryOnly(boolean advisoryOnly) { this.advisoryOnly = advisoryOnly; }
    public Instant getCreatedAt() { return createdAt; }
}
