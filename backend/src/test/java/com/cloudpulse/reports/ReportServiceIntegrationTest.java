package com.cloudpulse.reports;

import com.cloudpulse.auth.Role;
import com.cloudpulse.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ReportServiceIntegrationTest {

    @Autowired
    private ReportService reportService;

    private final CustomUserDetails adminActor = new CustomUserDetails(
            1L, "Aarav Mehta", "admin@cloudpulse.ai", "hash",
            Role.ADMIN, 1L, "CloudPulse Enterprise", true
    );

    @Test
    void exportsValidPdfAndCsvReports() {
        byte[] pdfBytes = reportService.exportPdf("EXECUTIVE_SUMMARY", null, adminActor);
        assertThat(pdfBytes.length).isGreaterThan(500);
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");

        byte[] csvBytes = reportService.exportCsv("FINOPS_COST", null, adminActor);
        String csv = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csv).contains("Provider,Service,30d Spend (USD),Share (%)");
        assertThat(csv).contains("AWS");
    }
}
