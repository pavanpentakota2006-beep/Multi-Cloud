package com.cloudpulse.cloud;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CloudRegionRepository extends JpaRepository<CloudRegion, Long> {
    List<CloudRegion> findByCloudAccountId(Long cloudAccountId);
}
