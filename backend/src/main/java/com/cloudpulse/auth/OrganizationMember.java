package com.cloudpulse.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "organization_members")
public class OrganizationMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Role role;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt = Instant.now();

    public OrganizationMember() {}

    public OrganizationMember(User user, Organization organization, Role role) {
        this.user = user;
        this.organization = organization;
        this.role = role;
        this.joinedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Organization getOrganization() { return organization; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Instant getJoinedAt() { return joinedAt; }
}
