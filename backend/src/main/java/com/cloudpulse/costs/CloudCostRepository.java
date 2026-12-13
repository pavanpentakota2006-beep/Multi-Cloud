package com.cloudpulse.costs;

import com.cloudpulse.cloud.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface CloudCostRepository extends JpaRepository<CloudCost, Long> {
    List<CloudCost> findByBillingDateBetweenOrderByBillingDateAsc(LocalDate start, LocalDate end);
    List<CloudCost> findByProviderAndBillingDateBetweenOrderByBillingDateAsc(CloudProvider provider, LocalDate start, LocalDate end);
}
