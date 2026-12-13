package com.cloudpulse.costs;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
}
