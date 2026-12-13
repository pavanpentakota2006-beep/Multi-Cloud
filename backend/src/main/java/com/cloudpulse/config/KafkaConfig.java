package com.cloudpulse.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "cloudpulse.kafka.enabled", havingValue = "true")
public class KafkaConfig {

    @Value("${cloudpulse.kafka.topic-metrics:cloudpulse.metrics}")
    private String metricsTopic;

    @Value("${cloudpulse.kafka.topic-alerts:cloudpulse.alerts}")
    private String alertsTopic;

    @Bean
    public NewTopic metricsTopic() {
        return TopicBuilder.name(metricsTopic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic alertsTopic() {
        return TopicBuilder.name(alertsTopic).partitions(3).replicas(1).build();
    }
}
