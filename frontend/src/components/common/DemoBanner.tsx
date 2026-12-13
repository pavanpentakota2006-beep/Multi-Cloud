import React from 'react';
import { Info } from 'lucide-react';
import { Link } from 'react-router-dom';

export const DemoBanner: React.FC<{ demoMode?: boolean }> = ({ demoMode = true }) => {
  if (!demoMode) return null;

  return (
    <div className="rounded-lg border border-violet-500/30 bg-violet-500/10 px-4 py-2.5 flex flex-wrap items-center justify-between gap-2 text-xs">
      <div className="flex items-center gap-2 text-violet-200 dark:text-violet-200 text-slate-700">
        <Info className="h-4 w-4 text-violet-400 shrink-0" />
        <span>
          <strong className="font-semibold text-violet-500 dark:text-violet-300">DEMO PREVIEW:</strong>{' '}
          Illustrative multi-cloud telemetry & billing preview — not live production data.
        </span>
      </div>
      <Link
        to="/providers"
        className="text-xs font-medium text-cyan-500 hover:text-cyan-400 underline underline-offset-2"
      >
        Connect Live AWS / Azure / GCP Account →
      </Link>
    </div>
  );
};
