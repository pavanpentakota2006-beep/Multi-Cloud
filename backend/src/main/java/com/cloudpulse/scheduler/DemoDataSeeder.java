package com.cloudpulse.scheduler;

import com.cloudpulse.ai.AiInsight;
import com.cloudpulse.ai.AiInsightRepository;
import com.cloudpulse.alerts.Alert;
import com.cloudpulse.alerts.AlertRepository;
import com.cloudpulse.alerts.AlertRule;
import com.cloudpulse.alerts.AlertRuleRepository;
import com.cloudpulse.auth.*;
import com.cloudpulse.cloud.*;
import com.cloudpulse.cloud.dto.CloudDtos.CloudCostSample;
import com.cloudpulse.costs.Budget;
import com.cloudpulse.costs.BudgetRepository;
import com.cloudpulse.costs.CloudCost;
import com.cloudpulse.costs.CloudCostRepository;
import com.cloudpulse.incidents.Incident;
import com.cloudpulse.incidents.IncidentRepository;
import com.cloudpulse.kubernetes.KubernetesCluster;
import com.cloudpulse.kubernetes.KubernetesClusterRepository;
import com.cloudpulse.logs.InfrastructureLog;
import com.cloudpulse.logs.InfrastructureLogRepository;
import com.cloudpulse.monitoring.MetricsRepository;
import com.cloudpulse.monitoring.ResourceMetric;
import com.cloudpulse.notifications.Notification;
import com.cloudpulse.notifications.NotificationRepository;
import com.cloudpulse.reports.ReportSchedule;
import com.cloudpulse.reports.ReportScheduleRepository;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import com.cloudpulse.security.SecurityFinding;
import com.cloudpulse.security.SecurityFindingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final boolean demoMode;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final CloudAccountRepository accountRepository;
    private final CloudRegionRepository regionRepository;
    private final CloudService cloudService;
    private final CloudResourceRepository resourceRepository;
    private final MetricsRepository metricsRepository;
    private final CloudCostRepository costRepository;
    private final BudgetRepository budgetRepository;
    private final AlertRuleRepository alertRuleRepository;
    private final AlertRepository alertRepository;
    private final IncidentRepository incidentRepository;
    private final SecurityFindingRepository securityRepository;
    private final KubernetesClusterRepository k8sRepository;
    private final InfrastructureLogRepository logRepository;
    private final AiInsightRepository insightRepository;
    private final NotificationRepository notificationRepository;
    private final ReportScheduleRepository reportScheduleRepository;

    public DemoDataSeeder(
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode,
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            PasswordEncoder passwordEncoder,
            CloudAccountRepository accountRepository,
            CloudRegionRepository regionRepository,
            CloudService cloudService,
            CloudResourceRepository resourceRepository,
            MetricsRepository metricsRepository,
            CloudCostRepository costRepository,
            BudgetRepository budgetRepository,
            AlertRuleRepository alertRuleRepository,
            AlertRepository alertRepository,
            IncidentRepository incidentRepository,
            SecurityFindingRepository securityRepository,
            KubernetesClusterRepository k8sRepository,
            InfrastructureLogRepository logRepository,
            AiInsightRepository insightRepository,
            NotificationRepository notificationRepository,
            ReportScheduleRepository reportScheduleRepository
    ) {
        this.demoMode = demoMode;
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.accountRepository = accountRepository;
        this.regionRepository = regionRepository;
        this.cloudService = cloudService;
        this.resourceRepository = resourceRepository;
        this.metricsRepository = metricsRepository;
        this.costRepository = costRepository;
        this.budgetRepository = budgetRepository;
        this.alertRuleRepository = alertRuleRepository;
        this.alertRepository = alertRepository;
        this.incidentRepository = incidentRepository;
        this.securityRepository = securityRepository;
        this.k8sRepository = k8sRepository;
        this.logRepository = logRepository;
        this.insightRepository = insightRepository;
        this.notificationRepository = notificationRepository;
        this.reportScheduleRepository = reportScheduleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!demoMode || userRepository.count() > 0) {
            return;
        }
        log.info("Seeding CloudPulse AI illustrative multi-cloud demo dataset...");

        Organization org = organizationRepository.save(
                new Organization("CloudPulse Enterprise", "cloudpulse-enterprise", "ENTERPRISE"));

        String hash = passwordEncoder.encode("CloudPulse#2026");
        User admin = userRepository.save(new User("Aarav Mehta", "admin@cloudpulse.ai", hash, Role.ADMIN));
        User devops = userRepository.save(new User("Elena Vance", "devops@cloudpulse.ai", hash, Role.DEVOPS));
        User sec = userRepository.save(new User("Marcus Chen", "security@cloudpulse.ai", hash, Role.SECURITY_ANALYST));
        User viewer = userRepository.save(new User("Priya Nair", "viewer@cloudpulse.ai", hash, Role.VIEWER));

        memberRepository.save(new OrganizationMember(admin, org, Role.ADMIN));
        memberRepository.save(new OrganizationMember(devops, org, Role.DEVOPS));
        memberRepository.save(new OrganizationMember(sec, org, Role.SECURITY_ANALYST));
        memberRepository.save(new OrganizationMember(viewer, org, Role.VIEWER));

        CloudAccount aws = createDemoAccount(org.getId(), CloudProvider.AWS, "AWS Production Core", "419283746501", "us-east-1");
        CloudAccount azure = createDemoAccount(org.getId(), CloudProvider.AZURE, "Azure Enterprise Hub", "7f3e21c0-4a9b-41d2-901a-8c2d5e6f7a01", "eastus");
        CloudAccount gcp = createDemoAccount(org.getId(), CloudProvider.GCP, "GCP Platform Mesh", "cloudpulse-prod-409218", "us-central1");

        seedMetricsHistory();
        seedCostsAndBudgets(org.getId(), aws.getId(), azure.getId(), gcp.getId());
        seedAlertsAndIncidents(org.getId(), devops.getId());
        seedSecurityFindings(org.getId());
        seedKubernetes(aws.getId(), azure.getId(), gcp.getId());
        seedLogsInsightsAndReports(org.getId());

        log.info("CloudPulse AI demo dataset initialized.");
    }

    private CloudAccount createDemoAccount(Long orgId, CloudProvider provider, String name, String externalId, String region) {
        CloudAccount account = new CloudAccount();
        account.setOrganizationId(orgId);
        account.setProvider(provider);
        account.setAccountName(name);
        account.setExternalAccountId(externalId);
        account.setCredentialReference("demo://" + provider.name().toLowerCase() + "/" + externalId);
        account.setAuthMode("DEMO_SIMULATED");
        account.setStatus("CONNECTED");
        account.setLastSyncedAt(Instant.now());
        CloudAccount saved = accountRepository.save(account);
        regionRepository.save(new CloudRegion(saved.getId(), region, region));
        cloudService.syncSingleAccountSafely(saved);
        return saved;
    }

    private void seedMetricsHistory() {
        List<CloudResource> resources = resourceRepository.findAll();
        Instant now = Instant.now();

        for (CloudResource r : resources) {
            boolean isStorage = "STORAGE".equalsIgnoreCase(r.getCategory());
            boolean isSpikeWorker = "i-0b44e81d77c2091b4".equals(r.getResourceId());
            boolean isIdleAws = "i-0f88c23a10d9984e7".equals(r.getResourceId());
            boolean isIdleGcp = "gce-dev-sandbox-04".equals(r.getResourceId());
            boolean isAzMemWarn = "az-vm-analytics-02".equals(r.getResourceId());

            for (int step = 24; step >= 0; step--) {
                Instant ts = now.minus(step * 30L, ChronoUnit.MINUTES);
                ResourceMetric m = new ResourceMetric();
                m.setResourceRefId(r.getId());
                m.setResourceId(r.getResourceId());
                m.setProvider(r.getProvider());
                m.setDataSource("DEMO_SIMULATED");
                m.setRecordedAt(ts);
                m.setAvailabilityPercent(r.getUptimePercent());

                if (isStorage) {
                    // Storage buckets must retain null CPU/RAM instead of fabricated zeroes
                    m.setCpuUsage(null);
                    m.setMemoryUsage(null);
                    m.setDiskUsage(r.getProvider() == CloudProvider.AWS ? 61.2 : (r.getProvider() == CloudProvider.AZURE ? 47.8 : 38.4));
                    m.setNetworkInMbps(55.0 + (step % 5) * 4.5);
                    m.setNetworkOutMbps(82.0 + (step % 4) * 6.0);
                    m.setLatencyMs(17.0 + (step % 3) * 1.8);
                } else if (isSpikeWorker) {
                    double cpu = step <= 2 ? 93.8 : 39.0 + (step % 6) * 2.1;
                    double mem = step <= 2 ? 86.4 : 58.0 + (step % 5) * 1.8;
                    m.setCpuUsage(cpu);
                    m.setMemoryUsage(mem);
                    m.setDiskUsage(68.4);
                    m.setNetworkInMbps(step <= 2 ? 328.0 : 124.0 + (step % 4) * 8.0);
                    m.setNetworkOutMbps(step <= 2 ? 412.0 : 140.0);
                    m.setLatencyMs(step <= 2 ? 148.0 : 28.0);
                } else if (isIdleAws || isIdleGcp) {
                    m.setCpuUsage(isIdleAws ? 4.2 + (step % 3) * 0.4 : 2.9 + (step % 3) * 0.3);
                    m.setMemoryUsage(isIdleAws ? 12.1 : 9.6);
                    m.setDiskUsage(21.0);
                    m.setNetworkInMbps(2.4);
                    m.setNetworkOutMbps(1.8);
                    m.setLatencyMs(11.0);
                } else if (isAzMemWarn) {
                    m.setCpuUsage(74.5 + (step % 4) * 1.4);
                    m.setMemoryUsage(step <= 3 ? 88.9 : 71.0 + (step % 4) * 1.5);
                    m.setDiskUsage(72.5);
                    m.setNetworkInMbps(205.0);
                    m.setNetworkOutMbps(178.0);
                    m.setLatencyMs(61.0);
                } else {
                    double base = r.getProvider() == CloudProvider.AWS ? 46.0 : (r.getProvider() == CloudProvider.AZURE ? 41.0 : 37.0);
                    m.setCpuUsage(base + Math.sin(step * 0.4) * 7.0);
                    m.setMemoryUsage(54.0 + Math.cos(step * 0.3) * 5.0);
                    m.setDiskUsage(46.0);
                    m.setNetworkInMbps(110.0 + (step % 5) * 9.0);
                    m.setNetworkOutMbps(94.0 + (step % 4) * 7.0);
                    m.setLatencyMs(21.0 + (step % 4) * 2.0);
                }
                metricsRepository.save(m);
            }
        }
    }

    private void seedCostsAndBudgets(Long orgId, Long awsId, Long azureId, Long gcpId) {
        saveCostSamples(awsId, cloudService.getAdapter(CloudProvider.AWS).fetchCosts());
        saveCostSamples(azureId, cloudService.getAdapter(CloudProvider.AZURE).fetchCosts());
        saveCostSamples(gcpId, cloudService.getAdapter(CloudProvider.GCP).fetchCosts());

        Budget global = new Budget();
        global.setOrganizationId(orgId);
        global.setName("Enterprise Multi-Cloud Monthly Cap");
        global.setProvider(null);
        global.setAmount(18000.0);
        global.setAlertThresholdPercent(80.0);
        budgetRepository.save(global);

        Budget awsBudget = new Budget();
        awsBudget.setOrganizationId(orgId);
        awsBudget.setName("AWS Production Workload Budget");
        awsBudget.setProvider(CloudProvider.AWS);
        awsBudget.setAmount(7200.0);
        awsBudget.setAlertThresholdPercent(85.0);
        budgetRepository.save(awsBudget);

        Budget gcpBudget = new Budget();
        gcpBudget.setOrganizationId(orgId);
        gcpBudget.setName("GCP Platform Budget");
        gcpBudget.setProvider(CloudProvider.GCP);
        gcpBudget.setAmount(5000.0);
        gcpBudget.setAlertThresholdPercent(80.0);
        budgetRepository.save(gcpBudget);
    }

    private void saveCostSamples(Long accountId, List<CloudCostSample> samples) {
        for (CloudCostSample s : samples) {
            CloudCost c = new CloudCost();
            c.setAccountId(accountId);
            c.setProvider(s.provider());
            c.setServiceName(s.serviceName());
            c.setRegion(s.region());
            c.setAmount(s.amount());
            c.setCurrency(s.currency());
            c.setBillingDate(s.billingDate());
            c.setDataSource(s.dataSource());
            costRepository.save(c);
        }
    }

    private void seedAlertsAndIncidents(Long orgId, Long devopsId) {
        AlertRule cpuRule = new AlertRule();
        cpuRule.setOrganizationId(orgId);
        cpuRule.setName("High CPU Saturation");
        cpuRule.setMetric("CPU");
        cpuRule.setOperator(">");
        cpuRule.setThreshold(85.0);
        cpuRule.setSeverity("CRITICAL");
        cpuRule.setCreatedBy("admin@cloudpulse.ai");
        cpuRule = alertRuleRepository.save(cpuRule);

        AlertRule memRule = new AlertRule();
        memRule.setOrganizationId(orgId);
        memRule.setName("Memory Pressure Threshold");
        memRule.setMetric("MEMORY");
        memRule.setOperator(">");
        memRule.setThreshold(85.0);
        memRule.setSeverity("WARNING");
        memRule.setCreatedBy("admin@cloudpulse.ai");
        memRule = alertRuleRepository.save(memRule);

        AlertRule latRule = new AlertRule();
        latRule.setOrganizationId(orgId);
        latRule.setName("Elevated Network Latency");
        latRule.setMetric("LATENCY");
        latRule.setOperator(">");
        latRule.setThreshold(120.0);
        latRule.setSeverity("WARNING");
        latRule.setCreatedBy("devops@cloudpulse.ai");
        latRule = alertRuleRepository.save(latRule);

        Alert a1 = new Alert();
        a1.setRuleId(cpuRule.getId());
        a1.setResourceId("i-0b44e81d77c2091b4");
        a1.setResourceName("ml-inference-worker-02");
        a1.setProvider(CloudProvider.AWS);
        a1.setMetric("CPU");
        a1.setObservedValue(93.8);
        a1.setThresholdValue(85.0);
        a1.setMessage("ml-inference-worker-02 (AWS): CPU observed at 93.80 (threshold > 85.00)");
        a1.setSeverity("CRITICAL");
        a1.setStatus("OPEN");
        a1.setDedupKey(cpuRule.getId() + ":i-0b44e81d77c2091b4");
        a1.setOccurrenceCount(4);
        a1 = alertRepository.save(a1);

        Alert a2 = new Alert();
        a2.setRuleId(memRule.getId());
        a2.setResourceId("az-vm-analytics-02");
        a2.setResourceName("az-spark-executor-vm");
        a2.setProvider(CloudProvider.AZURE);
        a2.setMetric("MEMORY");
        a2.setObservedValue(88.9);
        a2.setThresholdValue(85.0);
        a2.setMessage("az-spark-executor-vm (AZURE): MEMORY observed at 88.90 (threshold > 85.00)");
        a2.setSeverity("WARNING");
        a2.setStatus("OPEN");
        a2.setDedupKey(memRule.getId() + ":az-vm-analytics-02");
        a2.setOccurrenceCount(2);
        alertRepository.save(a2);

        Incident inc1 = new Incident();
        inc1.setOrganizationId(orgId);
        inc1.setTitle("Inference Worker CPU Saturation in us-east-1");
        inc1.setDescription("Sustained CPU spike > 93% observed on ml-inference-worker-02 correlated with elevated inference latency (148 ms).");
        inc1.setPriority("P1");
        inc1.setStatus("INVESTIGATING");
        inc1.setProvider(CloudProvider.AWS);
        inc1.setResourceId("i-0b44e81d77c2091b4");
        inc1.setAlertId(a1.getId());
        inc1.setAssigneeId(devopsId);
        inc1.setCreatedBy("admin@cloudpulse.ai");
        inc1.setAiSummary("Advisory triage: CPU rose from 41% baseline to 93.8% alongside 2.6x NetworkIn surge. Inspect autoscaling group & batch queue.");
        incidentRepository.save(inc1);

        Incident inc2 = new Incident();
        inc2.setOrganizationId(orgId);
        inc2.setTitle("Spark Executor Memory Pressure on Azure eastus");
        inc2.setDescription("Memory consumption reached 88.9% on az-spark-executor-vm during hourly aggregation.");
        inc2.setPriority("P2");
        inc2.setStatus("OPEN");
        inc2.setProvider(CloudProvider.AZURE);
        inc2.setResourceId("az-vm-analytics-02");
        inc2.setAssigneeId(devopsId);
        inc2.setCreatedBy("devops@cloudpulse.ai");
        inc2.setAiSummary("Advisory triage: check executor heap headroom and shuffle spill metrics.");
        incidentRepository.save(inc2);
    }

    private void seedSecurityFindings(Long orgId) {
        saveFinding(orgId, CloudProvider.AWS, "s3-cloudpulse-telemetry-archive", "STORAGE_EXPOSURE",
                "S3 Bucket Public Read ACL Policy Check",
                "Bucket telemetry-datalake-s3 has BlockPublicAcls disabled on legacy prefix.",
                "Enable S3 Block Public Access at bucket and account level after verifying read consumers.",
                "CRITICAL", 22);
        saveFinding(orgId, CloudProvider.AWS, "iam-role-ci-deployer", "IAM_PRIVILEGE",
                "Overly Permissive IAM Policy (Wildcard Resource)",
                "CI/CD role grants ec2:* across * resources instead of scoped deployment ARNs.",
                "Scope IAM policy actions to specific tagged staging/prod ARNs.",
                "HIGH", 14);
        saveFinding(orgId, CloudProvider.AZURE, "az-nsg-analytics-eastus", "NETWORK_EXPOSURE",
                "Network Security Group Allows SSH (Port 22) From 0.0.0.0/0",
                "Inbound rule priority 120 exposes SSH on az-spark-executor-vm subnet.",
                "Restrict SSH ingress to corporate VPN CIDR or Azure Bastion.",
                "HIGH", 15);
        saveFinding(orgId, CloudProvider.GCP, "gce-dev-sandbox-04", "ACCESS_PATTERN",
                "Unusual Service Account Key Usage Outside Primary Region",
                "Service account key authenticated from non-standard IP range at 03:14 UTC.",
                "Rotate service account key and migrate workload to Workload Identity Federation.",
                "MEDIUM", 8);
        saveFinding(orgId, CloudProvider.AZURE, "az-sql-ledger-01", "ENCRYPTION",
                "Audit Log Retention Below 90-Day Compliance Target",
                "Azure SQL auditing retention set to 30 days instead of 90 days.",
                "Update diagnostic settings retention policy to 90 days.",
                "LOW", 4);
    }

    private void saveFinding(Long orgId, CloudProvider provider, String resId, String cat, String title,
                             String desc, String rem, String sev, int points) {
        SecurityFinding f = new SecurityFinding();
        f.setOrganizationId(orgId);
        f.setProvider(provider);
        f.setResourceId(resId);
        f.setCategory(cat);
        f.setTitle(title);
        f.setDescription(desc);
        f.setRemediation(rem);
        f.setSeverity(sev);
        f.setStatus("OPEN");
        f.setRiskPoints(points);
        securityRepository.save(f);
    }

    private void seedKubernetes(Long awsId, Long azureId, Long gcpId) {
        saveCluster(awsId, CloudProvider.AWS, "prod-eks-core-cluster", "us-east-1", "1.31", 12, 12, 168, 166, 28, 64.2, 71.5, "HEALTHY");
        saveCluster(azureId, CloudProvider.AZURE, "aks-enterprise-mesh", "eastus", "1.30", 8, 7, 112, 106, 19, 73.8, 82.4, "DEGRADED");
        saveCluster(gcpId, CloudProvider.GCP, "gke-global-observability", "europe-west1", "1.31", 10, 10, 134, 134, 22, 49.5, 58.1, "HEALTHY");
    }

    private void saveCluster(Long accountId, CloudProvider provider, String name, String region, String ver,
                             int nodes, int readyNodes, int pods, int runningPods, int deploys,
                             double cpu, double mem, String status) {
        KubernetesCluster c = new KubernetesCluster();
        c.setAccountId(accountId);
        c.setProvider(provider);
        c.setClusterName(name);
        c.setRegion(region);
        c.setKubernetesVersion(ver);
        c.setNodeCount(nodes);
        c.setReadyNodes(readyNodes);
        c.setPodCount(pods);
        c.setRunningPods(runningPods);
        c.setDeploymentCount(deploys);
        c.setCpuUtilization(cpu);
        c.setMemoryUtilization(mem);
        c.setStatus(status);
        c.setDataSource("DEMO_SIMULATED");
        k8sRepository.save(c);
    }

    private void seedLogsInsightsAndReports(Long orgId) {
        saveLog(CloudProvider.AWS, "i-0b44e81d77c2091b4", "inference-engine", "ERROR",
                "Worker thread pool queue reached 96% capacity; request timeout after 148ms", "tr-98f1a22c", 2);
        saveLog(CloudProvider.AWS, "i-0b44e81d77c2091b4", "inference-engine", "WARN",
                "CPU throttling detected on vCPU cores 0-3 during batch scoring burst", "tr-98f1a22d", 5);
        saveLog(CloudProvider.AZURE, "az-vm-analytics-02", "spark-executor", "WARN",
                "JVM old-gen GC pause 1.84s; heap occupancy at 88.9%", "tr-74b0c910", 8);
        saveLog(CloudProvider.AWS, "rds-prod-orders-pg16", "postgres-16", "INFO",
                "Checkpoint completed in 312ms; 0 deadlocks detected", "tr-10a4e322", 12);
        saveLog(CloudProvider.GCP, "gke-autopilot-eu-west1", "otel-collector", "INFO",
                "Exported 4,210 metric points to Prometheus remote-write endpoint", "tr-51c8d77a", 15);
        saveLog(CloudProvider.AWS, "s3-cloudpulse-telemetry-archive", "s3-audit", "WARN",
                "Public ACL configuration drift flagged by security scanner", "tr-33f9e108", 22);

        AiInsight i1 = new AiInsight();
        i1.setOrganizationId(orgId);
        i1.setProvider(CloudProvider.AWS);
        i1.setResourceId("i-0b44e81d77c2091b4");
        i1.setCategory("PERFORMANCE_ANOMALY");
        i1.setTitle("High CPU saturation on ml-inference-worker-02");
        i1.setObservation("Observed CPU at 93.8% vs 35–50% historical baseline alongside a 2.6x NetworkIn surge.");
        i1.setRecommendation("1. Inspect active processes & thread pool saturation. 2. Evaluate horizontal autoscaling. 3. Check recent model rollout.");
        i1.setEvidence("24h baseline mean=42.1%, observed=93.8%, z-score=4.12");
        i1.setConfidence(0.94);
        i1.setPriority("HIGH");
        insightRepository.save(i1);

        AiInsight i2 = new AiInsight();
        i2.setOrganizationId(orgId);
        i2.setProvider(CloudProvider.GCP);
        i2.setResourceId("gce-dev-sandbox-04");
        i2.setCategory("FINOPS_OPTIMIZATION");
        i2.setTitle("Idle n2-highmem-8 VM detected in us-east4");
        i2.setObservation("gcp-idle-benchmark-vm averaged 2.9% CPU and 9.6% memory over 24 hours ($318.40/mo).");
        i2.setRecommendation("Advisory: downsize to e2-standard-2 or configure scheduled shutdown to save ~$206.96/mo.");
        i2.setEvidence("24h mean CPU=2.9%, mean RAM=9.6%, monthly cost=$318.40");
        i2.setConfidence(0.91);
        i2.setPriority("MEDIUM");
        insightRepository.save(i2);

        AiInsight i3 = new AiInsight();
        i3.setOrganizationId(orgId);
        i3.setProvider(CloudProvider.AWS);
        i3.setResourceId("s3-cloudpulse-telemetry-archive");
        i3.setCategory("SECURITY_POSTURE");
        i3.setTitle("Remediate S3 Public ACL exposure finding");
        i3.setObservation("telemetry-datalake-s3 has BlockPublicAcls disabled (-22 risk score impact).");
        i3.setRecommendation("Review bucket consumer policies and enable S3 Block Public Access with human approval.");
        i3.setEvidence("Finding category=STORAGE_EXPOSURE, severity=CRITICAL");
        i3.setConfidence(0.96);
        i3.setPriority("HIGH");
        insightRepository.save(i3);

        notificationRepository.save(new Notification(null,
                "CRITICAL Alert: High CPU Saturation",
                "ml-inference-worker-02 (AWS) CPU reached 93.8% (4 occurrences)", "CRITICAL"));
        notificationRepository.save(new Notification(null,
                "Security Finding: S3 Public ACL Check",
                "telemetry-datalake-s3 flagged for public access review", "WARNING"));

        ReportSchedule rs = new ReportSchedule();
        rs.setOrganizationId(orgId);
        rs.setName("Weekly Executive Multi-Cloud Brief");
        rs.setReportType("EXECUTIVE_SUMMARY");
        rs.setFormat("PDF");
        rs.setFrequency("WEEKLY");
        rs.setRecipientEmail("admin@cloudpulse.ai");
        reportScheduleRepository.save(rs);
    }

    private void saveLog(CloudProvider provider, String resourceId, String service, String level,
                         String msg, String traceId, int minsAgo) {
        InfrastructureLog entry = new InfrastructureLog();
        entry.setProvider(provider);
        entry.setResourceId(resourceId);
        entry.setServiceName(service);
        entry.setLevel(level);
        entry.setMessage(msg);
        entry.setTraceId(traceId);
        entry.setTimestamp(Instant.now().minus(minsAgo, ChronoUnit.MINUTES));
        logRepository.save(entry);
    }
}
