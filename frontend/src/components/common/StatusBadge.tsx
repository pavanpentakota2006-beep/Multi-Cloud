import React from 'react';
import { cn } from '../../utils/format';

interface StatusBadgeProps {
  status: string;
  className?: string;
}

const STYLE_MAP: Record<string, string> = {
  HEALTHY: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
  CONNECTED: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
  COMPLIANT: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
  ON_TRACK: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
  RESOLVED: 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30',
  WARNING: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  DEGRADED: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  AT_RISK: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  ACKNOWLEDGED: 'bg-sky-500/10 text-sky-400 border-sky-500/30',
  INVESTIGATING: 'bg-sky-500/10 text-sky-400 border-sky-500/30',
  MITIGATED: 'bg-indigo-500/10 text-indigo-400 border-indigo-500/30',
  CRITICAL: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  HIGH: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  EXCEEDED: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  DISCONNECTED: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  BREACHED: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  OPEN: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  ERROR: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  WARN: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  MEDIUM: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  P1: 'bg-rose-500/10 text-rose-400 border-rose-500/30',
  P2: 'bg-amber-500/10 text-amber-400 border-amber-500/30',
  P3: 'bg-sky-500/10 text-sky-400 border-sky-500/30',
  INFO: 'bg-slate-500/10 text-slate-400 border-slate-500/30',
  LOW: 'bg-slate-500/10 text-slate-400 border-slate-500/30',
  AWS: 'bg-orange-500/10 text-orange-400 border-orange-500/30',
  AZURE: 'bg-blue-500/10 text-blue-400 border-blue-500/30',
  GCP: 'bg-sky-500/10 text-sky-400 border-sky-500/30',
  LIVE_API: 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30',
  DEMO_SIMULATED: 'bg-violet-500/10 text-violet-400 border-violet-500/30',
};

export const StatusBadge: React.FC<StatusBadgeProps> = ({ status, className }) => {
  const key = (status || 'UNKNOWN').toUpperCase();
  const tone = STYLE_MAP[key] || 'bg-slate-500/10 text-slate-400 border-slate-500/30';

  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium tracking-wide uppercase',
        tone,
        className
      )}
    >
      {status}
    </span>
  );
};
