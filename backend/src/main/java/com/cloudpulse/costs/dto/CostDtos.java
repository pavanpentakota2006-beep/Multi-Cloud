package com.cloudpulse.costs.dto;

import com.cloudpulse.cloud.CloudProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class CostDtos {

    private CostDtos() {}

    public record DailyCostTrend(
            LocalDate date,
            double aws,
            double azure,
            double gcp,
            double total
    ) {}

    public record ServiceSpendItem(
            CloudProvider provider,
            String serviceName,
            double amount,
            double sharePercent
    ) {}

    public record BudgetUtilization(
            Long id,
            String name,
            CloudProvider provider,
            double limitAmount,
            double spentAmount,
            double utilizationPercent,
            double alertThresholdPercent,
            String status
    ) {}

    public record OptimizationCandidate(
            String resourceId,
            String resourceName,
            CloudProvider provider,
            String resourceType,
            Double avgCpu,
            Double avgMemory,
            double currentMonthlyCost,
            double estimatedMonthlySavings,
            String recommendation
    ) {}

    public record CostSummaryResponse(
            double totalMonthlySpend,
            double previousPeriodSpend,
            double changePercent,
            Map<String, Double> spendByProvider,
            List<DailyCostTrend> dailyTrend,
            List<ServiceSpendItem> topServices,
            List<BudgetUtilization> budgets,
            List<OptimizationCandidate> idleOptimizations,
            double totalPotentialSavings,
            boolean demoMode
    ) {}

    public record ForecastPoint(
            LocalDate date,
            Double actualAmount,
            Double predictedAmount,
            Double lowerBound,
            Double upperBound
    ) {}

    public record CostForecastResponse(
            double projectedNext30Days,
            double dailyGrowthSlope,
            String trendDirection,
            String methodology,
            List<ForecastPoint> points
    ) {}

    public record CreateBudgetRequest(
            @NotBlank String name,
            CloudProvider provider,
            @NotNull @Positive Double amount,
            Double alertThresholdPercent
    ) {}
}
