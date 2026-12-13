package com.cloudpulse.alerts;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
    List<AlertRule> findByEnabledTrue();
    List<AlertRule> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
}
