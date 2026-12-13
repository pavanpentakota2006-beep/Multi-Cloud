package com.cloudpulse.security;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SecurityFindingRepository extends JpaRepository<SecurityFinding, Long> {
    List<SecurityFinding> findByOrganizationIdOrderByDetectedAtDesc(Long organizationId);
}
