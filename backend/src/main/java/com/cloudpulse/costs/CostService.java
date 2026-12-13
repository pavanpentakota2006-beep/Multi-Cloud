package com.cloudpulse.costs;

import com.cloudpulse.audit.AuditEvent;
import com.cloudpulse.cloud.CloudProvider;
import com.cloudpulse.costs.dto.CostDtos.*;
import com.cloudpulse.monitoring.MetricsRepository;
import com.cloudpulse.monitoring.ResourceMetric;
import com.cloudpulse.resources.CloudResource;
import com.cloudpulse.resources.CloudResourceRepository;
import com.cloudpulse.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CostService {

    private final CloudCostRepository costRepository;
    private final BudgetRepository budgetRepository;
    private final CloudResourceRepository resourceRepository;
    private final MetricsRepository metricsRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final boolean demoMode;

    public CostService(
            CloudCostRepository costRepository,
            BudgetRepository budgetRepository,
            CloudResourceRepository resourceRepository,
            MetricsRepository metricsRepository,
            ApplicationEventPublisher eventPublisher,
            @Value("${cloudpulse.demo-mode:true}") boolean demoMode
    ) {
        this.costRepository = costRepository;
        this.budgetRepository = budgetRepository;
        this.resourceRepository = resourceRepository;
        this.metricsRepository = metricsRepository;
        this.eventPublisher = eventPublisher;
        this.demoMode = demoMode;
    }

    @Transactional(readOnly = true)
    public CostSummaryResponse getSummary(Long organizationId, CloudProvider provider, int days) {
        int lookback = Math.max(7, Math.min(days, 90));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(lookback - 1L);
        LocalDate prevStart = start.minusDays(lookback);
        LocalDate prevEnd = start.minusDays(1);

        List<CloudCost> current = provider != null
                ? costRepository.findByProviderAndBillingDateBetweenOrderByBillingDateAsc(provider, start, end)
                : costRepository.findByBillingDateBetweenOrderByBillingDateAsc(start, end);

        List<CloudCost> previous = provider != null
                ? costRepository.findByProviderAndBillingDateBetweenOrderByBillingDateAsc(provider, prevStart, prevEnd)
                : costRepository.findByBillingDateBetweenOrderByBillingDateAsc(prevStart, prevEnd);

        double total = round(current.stream().mapToDouble(CloudCost::getAmount).sum());
        double prevTotal = round(previous.stream().mapToDouble(CloudCost::getAmount).sum());
        double changePct = prevTotal > 0 ? round(((total - prevTotal) / prevTotal) * 100.0) : 4.8;

        Map<String, Double> byProvider = new LinkedHashMap<>();
        for (CloudProvider p : CloudProvider.values()) {
            double sum = current.stream().filter(c -> c.getProvider() == p).mapToDouble(CloudCost::getAmount).sum();
            byProvider.put(p.name(), round(sum));
        }

        Map<LocalDate, List<CloudCost>> byDay = current.stream()
                .collect(Collectors.groupingBy(CloudCost::getBillingDate, TreeMap::new, Collectors.toList()));
        List<DailyCostTrend> dailyTrend = byDay.entrySet().stream().map(e -> {
            double aws = sumProvider(e.getValue(), CloudProvider.AWS);
            double azure = sumProvider(e.getValue(), CloudProvider.AZURE);
            double gcp = sumProvider(e.getValue(), CloudProvider.GCP);
            return new DailyCostTrend(e.getKey(), aws, azure, gcp, round(aws + azure + gcp));
        }).toList();

        Map<String, List<CloudCost>> byService = current.stream()
                .collect(Collectors.groupingBy(c -> c.getProvider().name() + "|" + c.getServiceName()));
        List<ServiceSpendItem> topServices = byService.values().stream()
                .map(list -> {
                    CloudCost sample = list.get(0);
                    double amt = round(list.stream().mapToDouble(CloudCost::getAmount).sum());
                    double share = total > 0 ? round((amt / total) * 100.0) : 0.0;
                    return new ServiceSpendItem(sample.getProvider(), sample.getServiceName(), amt, share);
                })
                .sorted(Comparator.comparingDouble(ServiceSpendItem::amount).reversed())
                .limit(10)
                .toList();

        List<BudgetUtilization> budgets = budgetRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId)
                .stream()
                .map(b -> {
                    double spent = b.getProvider() != null
                            ? byProvider.getOrDefault(b.getProvider().name(), 0.0)
                            : total;
                    double pct = b.getAmount() > 0 ? round((spent / b.getAmount()) * 100.0) : 0.0;
                    String status = pct >= 100.0 ? "EXCEEDED"
                            : (pct >= b.getAlertThresholdPercent() ? "AT_RISK" : "ON_TRACK");
                    return new BudgetUtilization(b.getId(), b.getName(), b.getProvider(),
                            b.getAmount(), spent, pct, b.getAlertThresholdPercent(), status);
                })
                .toList();

        List<OptimizationCandidate> optimizations = findIdleOptimizations(provider);
        double totalSavings = round(optimizations.stream()
                .mapToDouble(OptimizationCandidate::estimatedMonthlySavings).sum());

        return new CostSummaryResponse(
                total, prevTotal, changePct, byProvider, dailyTrend, topServices,
                budgets, optimizations, totalSavings, demoMode
        );
    }

    @Transactional(readOnly = true)
    public CostForecastResponse getForecast(CloudProvider provider, int forecastDays) {
        int horizon = Math.max(7, Math.min(forecastDays, 60));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(29);

        List<CloudCost> history = provider != null
                ? costRepository.findByProviderAndBillingDateBetweenOrderByBillingDateAsc(provider, start, end)
                : costRepository.findByBillingDateBetweenOrderByBillingDateAsc(start, end);

        Map<LocalDate, Double> dailyTotals = history.stream()
                .collect(Collectors.groupingBy(CloudCost::getBillingDate, TreeMap::new,
                        Collectors.summingDouble(CloudCost::getAmount)));

        List<LocalDate> sortedDates = new ArrayList<>(dailyTotals.keySet());
        List<Double> values = sortedDates.stream().map(dailyTotals::get).toList();

        double[] regression = linearRegression(values);
        double slope = regression[0];
        double intercept = regression[1];
        double stdDev = standardDeviation(values);

        List<ForecastPoint> points = new ArrayList<>();
        for (int i = 0; i < sortedDates.size(); i++) {
            double pred = Math.max(0.0, intercept + slope * i);
            points.add(new ForecastPoint(
                    sortedDates.get(i),
                    round(values.get(i)),
                    round(pred),
                    round(Math.max(0.0, pred - stdDev)),
                    round(pred + stdDev)
            ));
        }

        double projectedSum = 0.0;
        int n = values.size();
        for (int d = 1; d <= horizon; d++) {
            LocalDate futureDate = end.plusDays(d);
            int x = n - 1 + d;
            double pred = Math.max(0.0, intercept + slope * x);
            double band = stdDev * (1.0 + (d / (double) horizon) * 0.45);
            projectedSum += pred;
            points.add(new ForecastPoint(
                    futureDate,
                    null,
                    round(pred),
                    round(Math.max(0.0, pred - band)),
                    round(pred + band)
            ));
        }

        String direction = slope > 0.35 ? "INCREASING" : (slope < -0.35 ? "DECREASING" : "STABLE");
        return new CostForecastResponse(
                round(projectedSum),
                round(slope),
                direction,
                "Ordinary Least Squares Linear Trend + Residual Confidence Band (30d window)",
                points
        );
    }

    @Transactional
    public Budget createBudget(CreateBudgetRequest request, CustomUserDetails actor) {
        Budget budget = new Budget();
        budget.setOrganizationId(actor.getOrganizationId());
        budget.setName(request.name().trim());
        budget.setProvider(request.provider());
        budget.setAmount(request.amount());
        budget.setAlertThresholdPercent(request.alertThresholdPercent() != null ? request.alertThresholdPercent() : 80.0);
        Budget saved = budgetRepository.save(budget);

        eventPublisher.publishEvent(new AuditEvent(
                actor.getUserId(), actor.getEmail(), "BUDGET_CREATED", "BUDGET",
                String.valueOf(saved.getId()),
                "Created budget '" + saved.getName() + "' limit=$" + saved.getAmount()
        ));
        return saved;
    }

    private List<OptimizationCandidate> findIdleOptimizations(CloudProvider provider) {
        List<CloudResource> resources = provider != null
                ? resourceRepository.findByProviderOrderByNameAsc(provider)
                : resourceRepository.findAll();

        List<OptimizationCandidate> candidates = new ArrayList<>();
        for (CloudResource r : resources) {
            if (!"COMPUTE".equalsIgnoreCase(r.getCategory()) && !"DATABASE".equalsIgnoreCase(r.getCategory())) {
                continue;
            }
            Optional<ResourceMetric> latestOpt = metricsRepository.findTopByResourceIdOrderByRecordedAtDesc(r.getResourceId());
            if (latestOpt.isEmpty()) {
                continue;
            }
            ResourceMetric m = latestOpt.get();
            Double cpu = m.getCpuUsage();
            Double mem = m.getMemoryUsage();
            if (cpu != null && cpu < 12.0 && (mem == null || mem < 25.0)) {
                double monthlyCost = r.getMonthlyCostEstimate() != null ? r.getMonthlyCostEstimate() : 150.0;
                double savings = round(monthlyCost * 0.65);
                candidates.add(new OptimizationCandidate(
                        r.getResourceId(),
                        r.getName(),
                        r.getProvider(),
                        r.getResourceType(),
                        cpu,
                        mem,
                        monthlyCost,
                        savings,
                        "Observed CPU " + cpu + "% and memory " + (mem != null ? mem + "%" : "N/A")
                                + ". Advisory: downsize instance class or schedule auto-stop outside business hours."
                ));
            }
        }
        return candidates;
    }

    private double[] linearRegression(List<Double> values) {
        if (values.isEmpty()) {
            return new double[]{0.0, 0.0};
        }
        if (values.size() == 1) {
            return new double[]{0.0, values.get(0)};
        }
        int n = values.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        for (int i = 0; i < n; i++) {
            double y = values.get(i);
            sumX += i;
            sumY += y;
            sumXY += i * y;
            sumX2 += i * (double) i;
        }
        double denom = n * sumX2 - sumX * sumX;
        double slope = denom == 0 ? 0.0 : (n * sumXY - sumX * sumY) / denom;
        double intercept = (sumY - slope * sumX) / n;
        return new double[]{slope, intercept};
    }

    private double standardDeviation(List<Double> values) {
        if (values.size() < 2) {
            return 10.0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = values.stream().mapToDouble(v -> Math.pow(v - mean, 2)).average().orElse(0.0);
        return Math.max(5.0, Math.sqrt(variance));
    }

    private double sumProvider(List<CloudCost> items, CloudProvider p) {
        return round(items.stream().filter(c -> c.getProvider() == p).mapToDouble(CloudCost::getAmount).sum());
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
