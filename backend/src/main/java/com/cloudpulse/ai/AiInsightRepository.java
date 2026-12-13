package com.cloudpulse.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiInsightRepository extends JpaRepository<AiInsight, Long> {
    List<AiInsight> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
}
