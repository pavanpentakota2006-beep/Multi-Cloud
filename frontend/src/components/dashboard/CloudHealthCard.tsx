import React from 'react';
import type { CloudHealth } from '../../types';
import { StatusBadge } from '../common/StatusBadge';

const PROVIDER_META: Record<string, { label: string; accent: string; bar: string }> = {
  AWS: { label: 'Amazon Web Services', accent: 'text-orange-400', bar: 'bg-orange-400' },
  AZURE: { label: 'Microsoft Azure', accent: 'text-blue-400', bar: 'bg-blue-400' },
  GCP: { label: 'Google Cloud Platform', accent: 'text-sky-400', bar: 'bg-sky-400' },
};

export const CloudHealthCard: React.FC<{ health: CloudHealth }> = ({ health }) => {
  const meta = PROVIDER_META[health.provider] || {
    label: health.provider,
    accent: 'text-cyan-400',
    bar: 'bg-cyan-400',
  };

  return (
    <div className="card-panel p-5 space-y-3">
      <div className="flex items-center justify-between gap-2">
        <div>
          <div className={`text-sm font-bold ${meta.accent}`}>{health.provider}</div>
          <div className="text-[11px] text-muted">{meta.label}</div>
        </div>
        <StatusBadge status={health.status} />
      </div>

      <div className="flex items-end justify-between">
        <div className="text-3xl font-bold tabular-nums">{health.healthScore.toFixed(0)}%</div>
        <div className="text-xs text-muted tabular-nums">
          {health.healthyResources}/{health.totalResources} healthy
        </div>
      </div>

      <div className="h-2 rounded-full bg-elevated overflow-hidden">
        <div
          className={`h-full rounded-full ${meta.bar} transition-all duration-500`}
          style={{ width: `${Math.min(100, Math.max(0, health.healthScore))}%` }}
        />
      </div>

      <div className="flex items-center justify-between text-[11px] text-muted">
        <span className="truncate">{health.message}</span>
        <StatusBadge status={health.dataSource} />
      </div>
    </div>
  );
};
