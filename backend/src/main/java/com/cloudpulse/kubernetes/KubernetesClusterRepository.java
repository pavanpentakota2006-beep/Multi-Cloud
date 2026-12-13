package com.cloudpulse.kubernetes;

import com.cloudpulse.cloud.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface KubernetesClusterRepository extends JpaRepository<KubernetesCluster, Long> {
    List<KubernetesCluster> findByProviderOrderByClusterNameAsc(CloudProvider provider);
}
