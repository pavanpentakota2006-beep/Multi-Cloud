package com.cloudpulse.alerts;

import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.monitoring.MetricIngestedEvent;
import com.cloudpulse.notifications.NotificationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AlertDeduplicationTest {

    @Test
    void duplicateAlertsAreDeduplicatedAndIncrementOccurrenceCount() {
        AlertRepository alertRepo = mock(AlertRepository.class);
        AlertRuleRepository ruleRepo = mock(AlertRuleRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        AlertRule rule = new AlertRule();
        rule.setName("High CPU");
        rule.setMetric("CPU");
        rule.setOperator(">");
        rule.setThreshold(85.0);
        rule.setSeverity("CRITICAL");

        Alert existing = new Alert();
        existing.setResourceId("i-abc");
        existing.setOccurrenceCount(1);
        existing.setStatus("OPEN");
        existing.setDedupKey("null:i-abc");

        when(ruleRepo.findByEnabledTrue()).thenReturn(List.of(rule));
        when(alertRepo.findFirstByDedupKeyAndStatusIn(anyString(), anyList()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(alertRepo.save(any(Alert.class))).thenAnswer(inv -> inv.getArgument(0));

        AlertService service = new AlertService(
                alertRepo, ruleRepo, notificationService, publisher, new SimpleMeterRegistry());

        MetricIngestedEvent event = new MetricIngestedEvent(
                1L, "i-abc", "web-01", CloudProvider.AWS, 92.4, 60.0, 40.0, 120.0, 25.0);

        // First trigger creates new alert & dispatches notification
        service.onMetricIngested(event);
        verify(notificationService, times(1)).dispatch(any(), any(), any(), any(), anyBoolean(), any());

        // Second trigger deduplicates onto existing alert without re-notifying
        service.onMetricIngested(event);
        assertThat(existing.getOccurrenceCount()).isEqualTo(2);
        assertThat(existing.getObservedValue()).isEqualTo(92.4);
        verify(notificationService, times(1)).dispatch(any(), any(), any(), any(), anyBoolean(), any());
    }
}
