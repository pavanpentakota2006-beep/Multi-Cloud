package com.cloudpulse.resources;

import com.cloudpulse.cloud.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CloudResourceRepository extends JpaRepository<CloudResource, Long> {
    List<CloudResource> findByProviderOrderByNameAsc(CloudProvider provider);
    List<CloudResource> findByAccountId(Long accountId);
    Optional<CloudResource> findByAccountIdAndResourceId(Long accountId, String resourceId);
    Optional<CloudResource> findByResourceId(String resourceId);
    long countByAccountId(Long accountId);
    long countByProvider(CloudProvider provider);
    long countByStatus(String status);
}
