package com.cloudpulse.ai;

import com.cloudpulse.ai.dto.AiDtos.AiChatRequest;
import com.cloudpulse.auth.Role;
import com.cloudpulse.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AnomalyAndAiGroundingTest {

    @Autowired
    private AnomalyDetectionEngine anomalyEngine;

    @Autowired
    private AiService aiService;

    @Test
    void anomalyEngineDetectsCpuSpikeAndAiRemainsStrictlyAdvisory() {
        var anomalies = anomalyEngine.detectAnomalies();
        assertThat(anomalies).isNotEmpty();
        assertThat(anomalies.get(0).resourceId()).isEqualTo("i-0b44e81d77c2091b4");
        assertThat(anomalies.get(0).zScore()).isGreaterThan(2.0);
        assertThat(anomalies.get(0).isolationScore()).isGreaterThan(0.5);

        CustomUserDetails actor = new CustomUserDetails(
                1L, "Aarav Mehta", "admin@cloudpulse.ai", "hash",
                Role.ADMIN, 1L, "CloudPulse Enterprise", true);
        var insights = aiService.generateInsights(actor);
        assertThat(insights).isNotEmpty();
        assertThat(insights).allMatch(AiInsight::isAdvisoryOnly);

        var chat = aiService.chat(new AiChatRequest("Identify resources that are underutilized.", null), actor);
        assertThat(chat.advisoryOnly()).isTrue();
        assertThat(chat.answer()).contains("Advisory");
        assertThat(chat.evidenceCitations()).isNotEmpty();
    }
}
