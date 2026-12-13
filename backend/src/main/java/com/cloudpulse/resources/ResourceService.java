package com.cloudpulse.resources;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ResourceService {

    private final CloudResourceRepository resourceRepository;

    public ResourceService(CloudResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    @Transactional(readOnly = true)
    public List<CloudResource> listResources(CloudProvider provider, String category, String status, String query) {
        List<CloudResource> base = provider != null
                ? resourceRepository.findByProviderOrderByNameAsc(provider)
                : resourceRepository.findAll();

        return base.stream()
                .filter(r -> category == null || category.isBlank()
                        || r.getCategory().equalsIgnoreCase(category.trim()))
                .filter(r -> status == null || status.isBlank()
                        || r.getStatus().equalsIgnoreCase(status.trim()))
                .filter(r -> {
                    if (query == null || query.isBlank()) {
                        return true;
                    }
                    String q = query.trim().toLowerCase(Locale.ROOT);
                    return r.getName().toLowerCase(Locale.ROOT).contains(q)
                            || r.getResourceId().toLowerCase(Locale.ROOT).contains(q)
                            || r.getResourceType().toLowerCase(Locale.ROOT).contains(q)
                            || r.getRegion().toLowerCase(Locale.ROOT).contains(q);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public CloudResource getByResourceId(String resourceId) {
        return resourceRepository.findByResourceId(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + resourceId));
    }
}
