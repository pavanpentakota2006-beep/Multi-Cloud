import React from 'react';
import { LucideIcon } from 'lucide-react';
import { cn } from '../../utils/format';

interface MetricCardProps {
  title: string;
  value: string | number | null | undefined;
  subtitle?: string;
  icon: LucideIcon;
  tone?: 'cyan' | 'emerald' | 'amber' | 'rose' | 'violet';
  trend?: string;
}

const TONE_CLASSES: Record<string, string> = {
  cyan: 'text-cyan-400 bg-cyan-500/10 border-cyan-500/20',
  emerald: 'text-emerald-400 bg-emerald-500/10 border-emerald-500/20',
  amber: 'text-amber-400 bg-amber-500/10 border-amber-500/20',
  rose: 'text-rose-400 bg-rose-500/10 border-rose-500/20',
  violet: 'text-violet-400 bg-violet-500/10 border-violet-500/20',
};

export const MetricCard: React.FC<MetricCardProps> = ({
  title,
  value,
  subtitle,
  icon: Icon,
  tone = 'cyan',
  trend,
}) => {
  const displayValue = value === null || value === undefined || value === '' ? 'N/A' : value;

  return (
    <div className="card-panel p-5 flex flex-col justify-between gap-3 hover:border-cyan-500/40 transition-colors">
      <div className="flex items-start justify-between gap-2">
        <span className="text-xs font-medium text-muted">{title}</span>
        <div className={cn('p-2 rounded-lg border', TONE_CLASSES[tone])}>
          <Icon className="h-4 w-4" />
        </div>
      </div>

      <div>
        <div className="text-2xl font-bold tracking-tight text-foreground tabular-nums">
          {displayValue}
        </div>
        <div className="flex items-center justify-between gap-2 mt-1">
          {subtitle && <span className="text-[11px] text-muted">{subtitle}</span>}
          {trend && <span className="text-[11px] font-medium text-cyan-400">{trend}</span>}
        </div>
      </div>
    </div>
  );
};
