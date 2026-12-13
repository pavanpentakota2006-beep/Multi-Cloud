import React, { useEffect, useState } from 'react';
import { ShieldAlert, ShieldCheck } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { platformService } from '../services/platformService';
import type { SecuritySummaryResponse } from '../types';
import { MetricCard } from '../components/dashboard/MetricCard';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';

export const Security: React.FC = () => {
  const { provider } = useFilters();
  const [summary, setSummary] = useState<SecuritySummaryResponse | null>(null);
  const [severity, setSeverity] = useState<string>('');
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    platformService
      .getSecuritySummary(provider, severity || undefined)
      .then(setSummary)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider, severity]);

  const handleStatusUpdate = async (id: number, nextStatus: string) => {
    await platformService.updateFindingStatus(id, nextStatus);
    load();
  };

  if (loading || !summary) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Cloud Security Posture & Compliance Center</h1>
          <p className="text-xs text-muted mt-0.5">
            IAM privilege checks, public storage exposure detection, network rules, and access anomaly findings
          </p>
        </div>

        <select
          value={severity}
          onChange={(e) => setSeverity(e.target.value)}
          className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
        >
          <option value="">All Severities</option>
          <option value="CRITICAL">CRITICAL</option>
          <option value="HIGH">HIGH</option>
          <option value="MEDIUM">MEDIUM</option>
          <option value="LOW">LOW</option>
        </select>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <MetricCard
          title="Security Posture Score"
          value={`${summary.securityScore}/100`}
          subtitle="Weighted multi-cloud posture"
          icon={ShieldCheck}
          tone={summary.securityScore >= 75 ? 'emerald' : 'amber'}
        />
        <MetricCard
          title="Open Findings"
          value={summary.openFindings}
          subtitle={`${summary.criticalCount} critical • ${summary.highCount} high`}
          icon={ShieldAlert}
          tone="rose"
        />
        <MetricCard
          title="AWS / Azure Open"
          value={`${summary.findingsByProvider.AWS || 0} / ${summary.findingsByProvider.AZURE || 0}`}
          subtitle="Active cloud posture risks"
          icon={ShieldAlert}
          tone="amber"
        />
        <MetricCard
          title="GCP Open"
          value={summary.findingsByProvider.GCP || 0}
          subtitle="IAM & service account audits"
          icon={ShieldCheck}
          tone="cyan"
        />
      </div>

      <div className="space-y-3">
        {summary.findings.map((f) => (
          <div key={f.id} className="card-panel p-5 space-y-2.5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="space-y-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <StatusBadge status={f.severity} />
                  <StatusBadge status={f.status} />
                  <StatusBadge status={f.provider} />
                  <span className="text-xs font-mono text-muted">{f.category}</span>
                </div>
                <h3 className="text-sm font-bold">{f.title}</h3>
                <p className="text-xs text-muted">{f.description}</p>
              </div>

              <select
                value={f.status}
                onChange={(e) => handleStatusUpdate(f.id, e.target.value)}
                className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
              >
                <option value="OPEN">OPEN</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="RESOLVED">RESOLVED</option>
                <option value="SUPPRESSED">SUPPRESSED</option>
              </select>
            </div>

            <div className="p-3 rounded-lg bg-elevated/60 border border-border text-xs">
              <strong className="text-emerald-400">Recommended Remediation:</strong> {f.remediation}
            </div>
            <div className="text-[11px] font-mono text-muted">Target Resource: {f.resourceId}</div>
          </div>
        ))}
      </div>
    </div>
  );
};
