package com.cloudpulse.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "organizations")
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "plan_tier", nullable = false, length = 50)
    private String planTier = "ENTERPRISE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Organization() {}

    public Organization(String name, String slug, String planTier) {
        this.name = name;
        this.slug = slug;
        this.planTier = planTier;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getPlanTier() { return planTier; }
    public void setPlanTier(String planTier) { this.planTier = planTier; }
    public Instant getCreatedAt() { return createdAt; }
}
