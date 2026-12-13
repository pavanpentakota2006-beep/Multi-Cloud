import React, { useEffect, useState } from 'react';
import { Link, useOutletContext } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Cpu,
  DollarSign,
  Server,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { monitoringService } from '../services/monitoringService';
import type { DashboardOverview } from '../types';
import type { LiveTelemetryState } from '../hooks/useLiveTelemetry';
import { MetricCard } from '../components/dashboard/MetricCard';
import { CloudHealthCard } from '../components/dashboard/CloudHealthCard';
import { ResourceChart } from '../components/dashboard/ResourceChart';
import { CostChart } from '../components/dashboard/CostChart';
import { DemoBanner } from '../components/common/DemoBanner';
import { LoadingSkeleton } from '../components/common/Loading';
import { StatusBadge } from '../components/common/StatusBadge';
import { formatCurrency, formatMetric, formatTimestamp } from '../utils/format';

export const Dashboard: React.FC = () => {
  const { provider, hours } = useFilters();
  const live = useOutletContext<LiveTelemetryState>();
  const [data, setData] = useState<DashboardOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    setError(null);
    monitoringService
      .getDashboardOverview(provider, hours)
      .then(setData)
      .catch((e) => setError(e?.message || 'Failed to load dashboard overview'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider, hours]);

  if (loading && !data) return <LoadingSkeleton />;
  if (error && !data) {
    return (
      <div className="card-panel p-6 text-center space-y-3">
        <p className="text-sm text-rose-400">{error}</p>
        <button onClick={load} className="px-4 py-1.5 rounded-lg bg-cyan-500 text-slate-950 text-xs font-semibold">
          Retry
        </button>
      </div>
    );
  }
  if (!data) return null;

  const health = live?.health && !provider ? live.health : data.health;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Infrastructure Overview</h1>
          <p className="text-xs text-muted mt-0.5">
            Centralized AWS, Microsoft Azure, and Google Cloud observability & FinOps intelligence
          </p>
        </div>
        <div className="flex items-center gap-2 text-xs">
          <span className="text-muted">Avg Fleet CPU:</span>
          <span className="font-mono font-semibold text-cyan-400">{formatMetric(health.cpuUsage)}</span>
          <span className="text-muted ml-2">Memory:</span>
          <span className="font-mono font-semibold text-violet-400">{formatMetric(health.memoryUsage)}</span>
        </div>
      </div>

      <DemoBanner demoMode={data.demoMode} />

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <MetricCard
          title="Total Resources"
          value={health.totalResources}
          subtitle={`${health.connectedProviders} cloud providers active`}
          icon={Server}
          tone="cyan"
        />
        <MetricCard
          title="Healthy Resources"
          value={health.healthyResources}
          subtitle={`${health.warningResources} warning • ${health.criticalResources} critical`}
          icon={CheckCircle2}
          tone="emerald"
          trend={health.availability !== null ? `${health.availability.toFixed(2)}% SLA` : undefined}
        />
        <MetricCard
          title="Active Alerts"
          value={data.activeAlertsCount}
          subtitle="Deduplicated open incidents"
          icon={AlertTriangle}
          tone={data.activeAlertsCount > 0 ? 'rose' : 'emerald'}
        />
        <MetricCard
          title="30-Day Cloud Spend"
          value={formatCurrency(data.monthlySpend)}
          subtitle={`Potential savings: ${formatCurrency(data.potentialSavings)}/mo`}
          icon={DollarSign}
          tone="amber"
        />
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {data.providerHealth.map((ph) => (
          <CloudHealthCard key={ph.provider} health={ph} />
        ))}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-4">
        <div className="xl:col-span-2">
          <ResourceChart data={data.timeSeries} />
        </div>
        <CostChart spendByProvider={data.spendByProvider} />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="card-panel p-5 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Activity className="h-4 w-4 text-rose-400" />
              <h3 className="text-sm font-semibold">Active Alerts</h3>
            </div>
            <Link to="/alerts" className="text-xs text-cyan-400 hover:underline">
              View Alert Center →
            </Link>
          </div>
          {data.recentAlerts.length === 0 ? (
            <p className="text-xs text-muted py-4">All infrastructure alerts are resolved.</p>
          ) : (
            <div className="space-y-2.5">
              {data.recentAlerts.map((alert) => (
                <div key={alert.id} className="p-3 rounded-lg bg-elevated/60 border border-border flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2 flex-wrap">
                      <StatusBadge status={alert.severity} />
                      <StatusBadge status={alert.provider} />
                      <span className="text-xs font-semibold truncate">{alert.resourceName}</span>
                    </div>
                    <p className="text-xs text-muted mt-1">{alert.message}</p>
                    <div className="text-[10px] text-muted mt-1">
                      Last seen {formatTimestamp(alert.lastSeenAt)} • {alert.occurrenceCount}x occurrences
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card-panel p-5 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-cyan-400" />
              <h3 className="text-sm font-semibold">AI Advisory Insights</h3>
            </div>
            <div className="flex items-center gap-3">
              <span className="inline-flex items-center gap-1 text-xs text-emerald-400">
                <ShieldCheck className="h-3.5 w-3.5" /> Security {data.securityScore}/100
              </span>
              <Link to="/ai-insights" className="text-xs text-cyan-400 hover:underline">
                Open Copilot →
              </Link>
            </div>
          </div>
          <div className="space-y-2.5">
            {data.topInsights.map((insight) => (
              <div key={insight.id} className="p-3 rounded-lg bg-elevated/60 border border-border space-y-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-foreground">{insight.title}</span>
                  <StatusBadge status={insight.priority} />
                </div>
                <p className="text-xs text-muted leading-relaxed">{insight.observation}</p>
                <div className="flex items-center justify-between text-[10px] text-cyan-400 pt-1">
                  <span>Confidence: {(insight.confidence * 100).toFixed(0)}% • Advisory Only</span>
                  <span className="font-mono">{insight.category}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
