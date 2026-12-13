import React, { useEffect, useState } from 'react';
import { RefreshCw, ScrollText } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { platformService } from '../services/platformService';
import type { InfrastructureLog } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatTimestamp } from '../utils/format';

export const LogAnalytics: React.FC = () => {
  const { provider, searchQuery } = useFilters();
  const [logs, setLogs] = useState<InfrastructureLog[]>([]);
  const [level, setLevel] = useState<string>('');
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);

  const load = () => {
    setLoading(true);
    platformService
      .searchLogs({ provider, level: level || undefined, q: searchQuery || undefined })
      .then(setLogs)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider, level, searchQuery]);

  const handleSyncLogs = async () => {
    setSyncing(true);
    try {
      await platformService.syncLogs();
      load();
    } finally {
      setSyncing(false);
    }
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Centralized Log Analytics</h1>
          <p className="text-xs text-muted mt-0.5">
            Search, filter, and correlate multi-cloud infrastructure logs, CloudWatch Logs, and OpenTelemetry trace IDs
          </p>
        </div>

        <div className="flex items-center gap-2">
          <select
            value={level}
            onChange={(e) => setLevel(e.target.value)}
            className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
          >
            <option value="">All Levels</option>
            <option value="ERROR">ERROR</option>
            <option value="WARN">WARN</option>
            <option value="INFO">INFO</option>
          </select>

          <button
            onClick={handleSyncLogs}
            disabled={syncing}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border bg-elevated hover:border-cyan-500/40 text-xs font-medium transition"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${syncing ? 'animate-spin' : ''}`} /> Sync CloudWatch Logs
          </button>
        </div>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border flex items-center gap-2">
          <ScrollText className="h-4 w-4 text-cyan-400" />
          <h3 className="text-sm font-semibold">Log Stream ({logs.length} entries)</h3>
        </div>
        <div className="divide-y divide-border font-mono text-xs">
          {logs.map((entry) => (
            <div key={entry.id} className="p-3.5 hover:bg-elevated/40 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-[11px] text-muted">{formatTimestamp(entry.timestamp)}</span>
                <StatusBadge status={entry.level} />
                <StatusBadge status={entry.provider} />
                <span className="text-cyan-400">{entry.serviceName}</span>
                <span className="text-muted">({entry.resourceId})</span>
                {entry.traceId && (
                  <span className="text-[10px] px-1.5 py-0.5 rounded bg-elevated text-muted">
                    trace:{entry.traceId}
                  </span>
                )}
              </div>
              <div className="text-foreground">{entry.message}</div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
