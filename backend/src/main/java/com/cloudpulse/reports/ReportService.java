package com.cloudpulse.reports;

import com.cloudpulse.alerts.Alert;
import com.cloudpulse.alerts.AlertService;
import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.costs.CostService;
import com.cloudpulse.costs.dto.CostDtos.CostSummaryResponse;
import com.cloudpulse.monitoring.MonitoringService;
import com.cloudpulse.monitoring.dto.MonitoringDtos.InfrastructureHealthSummary;
import com.cloudpulse.monitoring.dto.MonitoringDtos.SlaReportItem;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.ResourceService;
import com.cloudpulse.security.CustomUserDetails;
import com.cloudpulse.security.SecurityFindingService;
import com.cloudpulse.security.SecurityFindingService.SecuritySummaryResponse;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReportService {

    private final ReportScheduleRepository scheduleRepository;
    private final MonitoringService monitoringService;
    private final ResourceService resourceService;
    private final CostService costService;
    private final AlertService alertService;
    private final SecurityFindingService securityFindingService;
    private final ApplicationEventPublisher eventPublisher;

    public ReportService(
            ReportScheduleRepository scheduleRepository,
            MonitoringService monitoringService,
            ResourceService resourceService,
            CostService costService,
            AlertService alertService,
            SecurityFindingService securityFindingService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.scheduleRepository = scheduleRepository;
        this.monitoringService = monitoringService;
        this.resourceService = resourceService;
        this.costService = costService;
        this.alertService = alertService;
        this.securityFindingService = securityFindingService;
        this.eventPublisher = eventPublisher;
    }

    public record CreateScheduleRequest(
            @NotBlank String name,
            @NotBlank String reportType,
            @NotBlank String format,
            @NotBlank String frequency,
            @NotBlank @Email String recipientEmail
    ) {}

    @Transactional(readOnly = true)
    public Map<String, Object> getReportsOverview(Long organizationId) {
        return Map.of(
                "availableTypes", List.of("EXECUTIVE_SUMMARY", "FINOPS_COST", "SECURITY_AUDIT", "SLA_COMPLIANCE"),
                "supportedFormats", List.of("PDF", "CSV"),
                "schedules", scheduleRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId)
        );
    }

    @Transactional
    public ReportSchedule createSchedule(CreateScheduleRequest req, CustomUserDetails actor) {
        ReportSchedule s = new ReportSchedule();
        s.setOrganizationId(actor.getOrganizationId());
        s.setName(req.name().trim());
        s.setReportType(req.reportType().trim().toUpperCase(Locale.ROOT));
        s.setFormat(req.format().trim().toUpperCase(Locale.ROOT));
        s.setFrequency(req.frequency().trim().toUpperCase(Locale.ROOT));
        s.setRecipientEmail(req.recipientEmail().trim());
        ReportSchedule saved = scheduleRepository.save(s);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "REPORT_SCHEDULE_CREATED", "REPORT_SCHEDULE",
                String.valueOf(saved.getId()), "Scheduled " + saved.getFormat() + " " + saved.getReportType()
        ));
        return saved;
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(String reportType, CloudProvider provider, CustomUserDetails actor) {
        String type = reportType != null ? reportType.toUpperCase(Locale.ROOT) : "EXECUTIVE_SUMMARY";
        StringBuilder csv = new StringBuilder();

        if ("FINOPS_COST".equals(type)) {
            CostSummaryResponse costs = costService.getSummary(actor.getOrganizationId(), provider, 30);
            csv.append("Provider,Service,30d Spend (USD),Share (%)\n");
            costs.topServices().forEach(s -> csv.append(String.format("%s,\"%s\",%.2f,%.2f\n",
                    s.provider(), s.serviceName(), s.amount(), s.sharePercent())));
        } else if ("SLA_COMPLIANCE".equals(type)) {
            List<SlaReportItem> sla = monitoringService.getSlaReport(provider);
            csv.append("Resource ID,Name,Provider,Type,Uptime (%),Target (%),Downtime (min),Status\n");
            sla.forEach(item -> csv.append(String.format("%s,\"%s\",%s,%s,%s,%.2f,%.1f,%s\n",
                    item.resourceId(), item.resourceName(), item.provider(), item.resourceType(),
                    item.uptimePercent() != null ? String.format("%.2f", item.uptimePercent()) : "N/A",
                    item.slaTargetPercent(), item.downtimeMinutes30d(), item.complianceStatus())));
        } else if ("SECURITY_AUDIT".equals(type)) {
            SecuritySummaryResponse sec = securityFindingService.getSummary(actor.getOrganizationId(), provider, null);
            csv.append("Finding ID,Provider,Resource,Severity,Status,Category,Title\n");
            sec.findings().forEach(f -> csv.append(String.format("%d,%s,%s,%s,%s,%s,\"%s\"\n",
                    f.getId(), f.getProvider(), f.getResourceId(), f.getSeverity(),
                    f.getStatus(), f.getCategory(), f.getTitle().replace("\"", "'"))));
        } else {
            List<CloudResource> resources = resourceService.listResources(provider, null, null, null);
            csv.append("Resource ID,Name,Provider,Category,Type,Region,Status,Monthly Est (USD),Data Source\n");
            resources.forEach(r -> csv.append(String.format("%s,\"%s\",%s,%s,%s,%s,%s,%s,%s\n",
                    r.getResourceId(), r.getName(), r.getProvider(), r.getCategory(), r.getResourceType(),
                    r.getRegion(), r.getStatus(),
                    r.getMonthlyCostEstimate() != null ? String.format("%.2f", r.getMonthlyCostEstimate()) : "N/A",
                    r.getDataSource())));
        }

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "REPORT_EXPORTED_CSV", "REPORT",
                type, "Exported CSV report (" + type + ")"
        ));
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] exportPdf(String reportType, CloudProvider provider, CustomUserDetails actor) {
        String type = reportType != null ? reportType.toUpperCase(Locale.ROOT) : "EXECUTIVE_SUMMARY";
        InfrastructureHealthSummary health = monitoringService.getInfrastructureHealth(provider);
        CostSummaryResponse costs = costService.getSummary(actor.getOrganizationId(), provider, 30);
        SecuritySummaryResponse sec = securityFindingService.getSummary(actor.getOrganizationId(), provider, null);
        List<Alert> alerts = alertService.listAlerts(provider, "OPEN", null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 42, 42);
        PdfWriter.getInstance(doc, baos);
        doc.open();

        Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 23, 42));
        Font subFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(100, 116, 139));
        Font sectionFont = new Font(Font.HELVETICA, 13, Font.BOLD, new Color(15, 23, 42));
        Font bodyFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(30, 41, 59));

        doc.add(new Paragraph("CloudPulse AI — Multi-Cloud Intelligence Report", titleFont));
        doc.add(new Paragraph("Report Type: " + type + " | Generated: " + Instant.now()
                + (health.demoMode() ? " | DEMO PREVIEW DATA" : " | LIVE TELEMETRY"), subFont));
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("1. Infrastructure & Reliability Overview", sectionFont));
        PdfPTable kpiTable = new PdfPTable(4);
        kpiTable.setWidthPercentage(100);
        kpiTable.setSpacingBefore(6);
        addHeaderCell(kpiTable, "Total Resources");
        addHeaderCell(kpiTable, "Healthy / Critical");
        addHeaderCell(kpiTable, "Avg CPU / Memory");
        addHeaderCell(kpiTable, "30d Spend / Security Score");
        kpiTable.addCell(new Phrase(String.valueOf(health.totalResources()), bodyFont));
        kpiTable.addCell(new Phrase(health.healthyResources() + " / " + health.criticalResources(), bodyFont));
        kpiTable.addCell(new Phrase(fmt(health.cpuUsage(), "%") + " / " + fmt(health.memoryUsage(), "%"), bodyFont));
        kpiTable.addCell(new Phrase("$" + costs.totalMonthlySpend() + " / " + sec.securityScore() + "/100", bodyFont));
        doc.add(kpiTable);
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("2. Cloud Provider Spend Breakdown (Last 30 Days)", sectionFont));
        PdfPTable costTable = new PdfPTable(3);
        costTable.setWidthPercentage(100);
        costTable.setSpacingBefore(6);
        addHeaderCell(costTable, "Provider");
        addHeaderCell(costTable, "Top Service");
        addHeaderCell(costTable, "Spend (USD)");
        costs.topServices().stream().limit(6).forEach(s -> {
            costTable.addCell(new Phrase(s.provider().name(), bodyFont));
            costTable.addCell(new Phrase(s.serviceName(), bodyFont));
            costTable.addCell(new Phrase("$" + String.format("%.2f", s.amount()), bodyFont));
        });
        doc.add(costTable);
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("3. Active Open Alerts (" + alerts.size() + ")", sectionFont));
        if (alerts.isEmpty()) {
            doc.add(new Paragraph("No open infrastructure alerts at report generation time.", bodyFont));
        } else {
            for (Alert a : alerts.stream().limit(8).toList()) {
                doc.add(new Paragraph("• [" + a.getSeverity() + "] " + a.getMessage()
                        + " (Occurrences: " + a.getOccurrenceCount() + ")", bodyFont));
            }
        }
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("4. Security Posture Highlights", sectionFont));
        sec.findings().stream().limit(5).forEach(f -> doc.add(new Paragraph(
                "• [" + f.getSeverity() + " / " + f.getProvider() + "] " + f.getTitle()
                        + " — Remediation: " + f.getRemediation(), bodyFont)));

        doc.close();

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "REPORT_EXPORTED_PDF", "REPORT",
                type, "Exported PDF report (" + type + ")"
        ));
        return baos.toByteArray();
    }

    private void addHeaderCell(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title, new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE)));
        cell.setBackgroundColor(new Color(15, 23, 42));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private String fmt(Double val, String unit) {
        return val != null ? String.format("%.1f%s", val, unit) : "N/A";
    }
}
