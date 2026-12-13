package com.cloudpulse.cloud;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CloudAccountRepository extends JpaRepository<CloudAccount, Long> {
    List<CloudAccount> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    List<CloudAccount> findByOrganizationIdAndProvider(Long organizationId, CloudProvider provider);
    Optional<CloudAccount> findByIdAndOrganizationId(Long id, Long organizationId);
}
