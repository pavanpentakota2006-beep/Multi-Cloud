import React, { useEffect, useState } from 'react';
import { DollarSign, Plus, TrendingUp, Zap } from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { useFilters } from '../context/FilterContext';
import { platformService } from '../services/platformService';
import type { CloudProvider, CostForecastResponse, CostSummaryResponse } from '../types';
import { MetricCard } from '../components/dashboard/MetricCard';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatCurrency, formatMetric } from '../utils/format';

export const CostAnalysis: React.FC = () => {
  const { provider } = useFilters();
  const [summary, setSummary] = useState<CostSummaryResponse | null>(null);
  const [forecast, setForecast] = useState<CostForecastResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [budgetModal, setBudgetModal] = useState(false);
  const [budgetForm, setBudgetForm] = useState({
    name: '',
    provider: '' as '' | CloudProvider,
    amount: 5000,
    alertThresholdPercent: 80,
  });

  const load = () => {
    setLoading(true);
    Promise.all([
      platformService.getCostSummary(provider, 30),
      platformService.getCostForecast(provider, 30),
    ])
      .then(([sum, fc]) => {
        setSummary(sum);
        setForecast(fc);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider]);

  const handleCreateBudget = async (e: React.FormEvent) => {
    e.preventDefault();
    await platformService.createBudget({
      name: budgetForm.name,
      provider: budgetForm.provider || null,
      amount: Number(budgetForm.amount),
      alertThresholdPercent: Number(budgetForm.alertThresholdPercent),
    });
    setBudgetModal(false);
    setBudgetForm({ name: '', provider: '', amount: 5000, alertThresholdPercent: 80 });
    load();
  };

  if (loading || !summary || !forecast) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Multi-Cloud FinOps & Cost Forecasting</h1>
          <p className="text-xs text-muted mt-0.5">
            Cross-cloud spend trends, linear time-series budget forecasts, and idle workload savings
          </p>
        </div>
        <button
          onClick={() => setBudgetModal(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
        >
          <Plus className="h-4 w-4" /> Create Budget
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="30-Day Total Spend"
          value={formatCurrency(summary.totalMonthlySpend)}
          subtitle={`Prev period: ${formatCurrency(summary.previousPeriodSpend)}`}
          icon={DollarSign}
          tone="cyan"
        />
        <MetricCard
          title="Projected Next 30 Days"
          value={formatCurrency(forecast.projectedNext30Days)}
          subtitle={`Trend: ${forecast.trendDirection} ($${forecast.dailyGrowthSlope}/day)`}
          icon={TrendingUp}
          tone="amber"
        />
        <MetricCard
          title="Identified Monthly Savings"
          value={formatCurrency(summary.totalPotentialSavings)}
          subtitle={`${summary.idleOptimizations.length} underutilized workloads`}
          icon={Zap}
          tone="emerald"
        />
        <MetricCard
          title="Top Cloud Spend"
          value={Object.entries(summary.spendByProvider).sort((a, b) => b[1] - a[1])[0]?.[0] || 'N/A'}
          subtitle={formatCurrency(Object.entries(summary.spendByProvider).sort((a, b) => b[1] - a[1])[0]?.[1])}
          icon={DollarSign}
          tone="violet"
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <div className="card-panel p-5">
          <h3 className="text-sm font-semibold mb-4">Daily Spend by Cloud Provider (USD)</h3>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={summary.dailyTrend}>
                <CartesianGrid strokeDasharray="3 3" stroke="rgba(148,163,184,0.12)" />
                <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#94a3b8' }} />
                <YAxis tick={{ fontSize: 11, fill: '#94a3b8' }} tickFormatter={(v) => `$${v}`} />
                <Tooltip contentStyle={{ backgroundColor: '#0d1322', border: '1px solid #1e293b', borderRadius: '8px', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Area type="monotone" dataKey="aws" stackId="1" name="AWS" stroke="#FF9900" fill="#FF9900" fillOpacity={0.35} />
                <Area type="monotone" dataKey="azure" stackId="1" name="Azure" stroke="#0078D4" fill="#0078D4" fillOpacity={0.35} />
                <Area type="monotone" dataKey="gcp" stackId="1" name="GCP" stroke="#38BDF8" fill="#38BDF8" fillOpacity={0.35} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-sm font-semibold">AI Spend Forecast (Actual vs Predicted)</h3>
            <span className="text-[10px] text-muted">{forecast.methodology}</span>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={forecast.points}>
                <CartesianGrid strokeDasharray="3 3" stroke="rgba(148,163,184,0.12)" />
                <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#94a3b8' }} />
                <YAxis tick={{ fontSize: 11, fill: '#94a3b8' }} tickFormatter={(v) => `$${v}`} />
                <Tooltip contentStyle={{ backgroundColor: '#0d1322', border: '1px solid #1e293b', borderRadius: '8px', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Line type="monotone" dataKey="actualAmount" name="Actual ($)" stroke="#22d3ee" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="predictedAmount" name="Forecast ($)" stroke="#f59e0b" strokeDasharray="5 5" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card-panel p-5 space-y-4">
        <h3 className="text-sm font-semibold">Budget Utilization Guardrails</h3>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {summary.budgets.map((b) => (
            <div key={b.id} className="p-4 rounded-lg bg-elevated/60 border border-border space-y-2">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold">{b.name}</span>
                <StatusBadge status={b.status} />
              </div>
              <div className="text-xs text-muted tabular-nums">
                {formatCurrency(b.spentAmount)} / {formatCurrency(b.limitAmount)} ({b.utilizationPercent.toFixed(1)}%)
              </div>
              <div className="h-2 rounded-full bg-surface overflow-hidden">
                <div
                  className={`h-full rounded-full ${
                    b.utilizationPercent >= 100 ? 'bg-rose-500' : b.utilizationPercent >= b.alertThresholdPercent ? 'bg-amber-400' : 'bg-emerald-400'
                  }`}
                  style={{ width: `${Math.min(100, b.utilizationPercent)}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border flex items-center justify-between">
          <h3 className="text-sm font-semibold">Idle & Over-Provisioned Resource Recommendations (Advisory Only)</h3>
          <span className="text-xs text-emerald-400 font-semibold">
            Save up to {formatCurrency(summary.totalPotentialSavings)}/mo
          </span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
              <tr>
                <th className="py-2.5 px-4">Resource</th>
                <th className="py-2.5 px-4">Cloud</th>
                <th className="py-2.5 px-4">Observed CPU</th>
                <th className="py-2.5 px-4">Current Cost</th>
                <th className="py-2.5 px-4">Est. Savings</th>
                <th className="py-2.5 px-4">Advisory Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {summary.idleOptimizations.map((opt) => (
                <tr key={opt.resourceId} className="hover:bg-elevated/40">
                  <td className="py-3 px-4">
                    <div className="font-semibold">{opt.resourceName}</div>
                    <div className="text-[10px] font-mono text-muted">{opt.resourceId}</div>
                  </td>
                  <td className="py-3 px-4"><StatusBadge status={opt.provider} /></td>
                  <td className="py-3 px-4 font-mono">{formatMetric(opt.avgCpu)}</td>
                  <td className="py-3 px-4 font-mono">{formatCurrency(opt.currentMonthlyCost)}</td>
                  <td className="py-3 px-4 font-mono text-emerald-400 font-semibold">{formatCurrency(opt.estimatedMonthlySavings)}</td>
                  <td className="py-3 px-4 text-muted max-w-md">{opt.recommendation}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {budgetModal && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form onSubmit={handleCreateBudget} className="card-panel w-full max-w-md p-6 space-y-4 text-xs">
            <h2 className="text-base font-bold">Create Monthly Cloud Budget</h2>
            <div>
              <label className="block text-muted mb-1">Budget Name</label>
              <input
                required
                value={budgetForm.name}
                onChange={(e) => setBudgetForm({ ...budgetForm, name: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-muted mb-1">Scope</label>
                <select
                  value={budgetForm.provider}
                  onChange={(e) => setBudgetForm({ ...budgetForm, provider: e.target.value as '' | CloudProvider })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="">All Clouds</option>
                  <option value="AWS">AWS</option>
                  <option value="AZURE">Azure</option>
                  <option value="GCP">GCP</option>
                </select>
              </div>
              <div>
                <label className="block text-muted mb-1">Monthly Limit (USD)</label>
                <input
                  type="number"
                  required
                  min={100}
                  value={budgetForm.amount}
                  onChange={(e) => setBudgetForm({ ...budgetForm, amount: Number(e.target.value) })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                />
              </div>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setBudgetModal(false)} className="px-4 py-2 rounded-lg border border-border">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-lg bg-cyan-500 text-slate-950 font-semibold">
                Save Budget
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
