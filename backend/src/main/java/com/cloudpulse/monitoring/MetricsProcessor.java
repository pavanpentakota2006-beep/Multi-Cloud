package com.cloudpulse.monitoring;

import com.cloudpulse.cloud.dto.CloudDtos.ResourceMetricSnapshot;
import com.cloudpulse.resources.CloudResource;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MetricsProcessor {

    private final MetricsRepository metricsRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectProvider<KafkaTemplate<String, String>> kafkaTemplateProvider;
    private final ObjectMapper objectMapper;
    private final Counter ingestedCounter;
    private final String metricsTopic;
    private final boolean kafkaEnabled;

    public MetricsProcessor(
            MetricsRepository metricsRepository,
            ApplicationEventPublisher eventPublisher,
            ObjectProvider<KafkaTemplate<String, String>> kafkaTemplateProvider,
            ObjectMapper objectMapper,
            MeterRegistry meterRegistry,
            @Value("${cloudpulse.kafka.topic-metrics:cloudpulse.metrics}") String metricsTopic,
            @Value("${cloudpulse.kafka.enabled:false}") boolean kafkaEnabled
    ) {
        this.metricsRepository = metricsRepository;
        this.eventPublisher = eventPublisher;
        this.kafkaTemplateProvider = kafkaTemplateProvider;
        this.objectMapper = objectMapper;
        this.metricsTopic = metricsTopic;
        this.kafkaEnabled = kafkaEnabled;
        this.ingestedCounter = Counter.builder("cloudpulse.metrics.ingested")
                .description("Number of cloud resource metric snapshots ingested")
                .register(meterRegistry);
    }

    @Transactional
    public ResourceMetric processAndStore(CloudResource resource, ResourceMetricSnapshot snapshot) {
        ResourceMetric entity = new ResourceMetric();
        entity.setResourceRefId(resource.getId());
        entity.setResourceId(resource.getResourceId());
        entity.setProvider(resource.getProvider());
        entity.setCpuUsage(snapshot.cpuUsage());
        entity.setMemoryUsage(snapshot.memoryUsage());
        entity.setDiskUsage(snapshot.diskUsage());
        entity.setNetworkInMbps(snapshot.networkInMbps());
        entity.setNetworkOutMbps(snapshot.networkOutMbps());
        entity.setLatencyMs(snapshot.latencyMs());
        entity.setAvailabilityPercent(snapshot.availabilityPercent());
        entity.setDataSource(snapshot.dataSource());
        entity.setRecordedAt(snapshot.recordedAt());

        ResourceMetric saved = metricsRepository.save(entity);
        ingestedCounter.increment();

        // Publish internal domain event for alert rule evaluation and caching
        eventPublisher.publishEvent(new MetricIngestedEvent(
                resource.getId(),
                resource.getResourceId(),
                resource.getName(),
                resource.getProvider(),
                snapshot.cpuUsage(),
                snapshot.memoryUsage(),
                snapshot.diskUsage(),
                snapshot.networkInMbps(),
                snapshot.latencyMs()
        ));

        // Forward to Kafka pipeline when enabled
        if (kafkaEnabled) {
            KafkaTemplate<String, String> kafkaTemplate = kafkaTemplateProvider.getIfAvailable();
            if (kafkaTemplate != null) {
                try {
                    kafkaTemplate.send(metricsTopic, resource.getResourceId(), objectMapper.writeValueAsString(snapshot));
                } catch (Exception ignored) {
                    // Do not fail telemetry ingestion on downstream Kafka transient issues
                }
            }
        }

        return saved;
    }
}
