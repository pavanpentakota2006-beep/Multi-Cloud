import React, { useEffect, useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { RefreshCw } from 'lucide-react';
import {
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
import { monitoringService } from '../services/monitoringService';
import type { MetricPoint, SlaReportItem, TimeSeriesBucket } from '../types';
import type { LiveTelemetryState } from '../hooks/useLiveTelemetry';
import { ResourceChart } from '../components/dashboard/ResourceChart';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatMetric, formatShortTime } from '../utils/format';

export const Monitoring: React.FC = () => {
  const { provider, hours } = useFilters();
  const live = useOutletContext<LiveTelemetryState>();
  const [selectedResource, setSelectedResource] = useState<string>('');
  const [latest, setLatest] = useState<MetricPoint[]>([]);
  const [history, setHistory] = useState<TimeSeriesBucket[]>([]);
  const [sla, setSla] = useState<SlaReportItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [collecting, setCollecting] = useState(false);

  const load = () => {
    setLoading(true);
    Promise.all([
      monitoringService.getMetrics({ provider, resourceId: selectedResource || undefined, hours }),
      monitoringService.getSla(provider),
    ])
      .then(([m, slaList]) => {
        setLatest(m.latest);
        setHistory(m.history);
        setSla(slaList);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider, selectedResource, hours]);

  const handleCollectNow = async () => {
    setCollecting(true);
    try {
      await monitoringService.collectNow();
      load();
    } finally {
      setCollecting(false);
    }
  };

  const displayLatest =
    live?.latestMetrics && live.latestMetrics.length > 0 && !provider && !selectedResource
      ? live.latestMetrics
      : latest;

  if (loading && latest.length === 0) return <LoadingSkeleton />;

  const chartSeries = history.map((h) => ({ ...h, label: formatShortTime(h.timestamp) }));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Real-Time Infrastructure Monitoring & SLA</h1>
          <p className="text-xs text-muted mt-0.5">
            Live WebSocket telemetry stream, multi-cloud CPU comparison, latency, and SLA uptime compliance
          </p>
        </div>

        <div className="flex items-center gap-2">
          <select
            value={selectedResource}
            onChange={(e) => setSelectedResource(e.target.value)}
            className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
          >
            <option value="">All Monitored Resources</option>
            {latest.map((m) => (
              <option key={m.resourceId} value={m.resourceId}>
                {m.resourceName} ({m.provider})
              </option>
            ))}
          </select>

          <button
            onClick={handleCollectNow}
            disabled={collecting}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${collecting ? 'animate-spin' : ''}`} />
            Collect Snapshot
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <ResourceChart data={history} title="CPU & Memory Telemetry" />

        <div className="card-panel p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-sm font-semibold">Provider CPU Comparison (%)</h3>
            <span className="text-[11px] text-muted">AWS vs Azure vs GCP</span>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={chartSeries}>
                <CartesianGrid strokeDasharray="3 3" stroke="rgba(148,163,184,0.12)" />
                <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#94a3b8' }} />
                <YAxis domain={[0, 100]} tick={{ fontSize: 11, fill: '#94a3b8' }} unit="%" />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#0d1322',
                    border: '1px solid #1e293b',
                    borderRadius: '8px',
                    fontSize: '12px',
                    color: '#f1f5f9',
                  }}
                />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Line type="monotone" dataKey="awsCpu" name="AWS CPU %" stroke="#FF9900" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="azureCpu" name="Azure CPU %" stroke="#0078D4" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="gcpCpu" name="GCP CPU %" stroke="#38BDF8" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border flex items-center justify-between">
          <h3 className="text-sm font-semibold">Latest Resource Telemetry Matrix</h3>
          <span className="text-[11px] text-muted">Missing telemetry shown as N/A</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
              <tr>
                <th className="py-2.5 px-4">Resource</th>
                <th className="py-2.5 px-4">Cloud</th>
                <th className="py-2.5 px-4">CPU</th>
                <th className="py-2.5 px-4">Memory</th>
                <th className="py-2.5 px-4">Disk</th>
                <th className="py-2.5 px-4">Net In / Out</th>
                <th className="py-2.5 px-4">Latency</th>
                <th className="py-2.5 px-4">Source</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {displayLatest.map((m) => (
                <tr key={m.resourceId} className="hover:bg-elevated/40">
                  <td className="py-2.5 px-4">
                    <div className="font-semibold">{m.resourceName}</div>
                    <div className="text-[10px] font-mono text-muted">{m.resourceId}</div>
                  </td>
                  <td className="py-2.5 px-4">
                    <StatusBadge status={m.provider} />
                  </td>
                  <td className={`py-2.5 px-4 font-mono tabular-nums ${(m.cpuUsage ?? 0) > 85 ? 'text-rose-400 font-bold' : ''}`}>
                    {formatMetric(m.cpuUsage)}
                  </td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">{formatMetric(m.memoryUsage)}</td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">{formatMetric(m.diskUsage)}</td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">
                    {formatMetric(m.networkInMbps, ' Mbps')} / {formatMetric(m.networkOutMbps, ' Mbps')}
                  </td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">{formatMetric(m.latencyMs, ' ms', 0)}</td>
                  <td className="py-2.5 px-4">
                    <StatusBadge status={m.dataSource} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border flex items-center justify-between">
          <h3 className="text-sm font-semibold">SLA Availability & Uptime Compliance (99.90% Target)</h3>
          <span className="text-[11px] text-muted">30-day rolling window</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
              <tr>
                <th className="py-2.5 px-4">Service / Resource</th>
                <th className="py-2.5 px-4">Cloud</th>
                <th className="py-2.5 px-4">Type</th>
                <th className="py-2.5 px-4">Uptime</th>
                <th className="py-2.5 px-4">Downtime (30d)</th>
                <th className="py-2.5 px-4">SLA Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {sla.map((item) => (
                <tr key={item.resourceId} className="hover:bg-elevated/40">
                  <td className="py-2.5 px-4 font-semibold">{item.resourceName}</td>
                  <td className="py-2.5 px-4"><StatusBadge status={item.provider} /></td>
                  <td className="py-2.5 px-4">{item.resourceType}</td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">{formatMetric(item.uptimePercent, '%', 2)}</td>
                  <td className="py-2.5 px-4 font-mono tabular-nums">{item.downtimeMinutes30d.toFixed(1)} min</td>
                  <td className="py-2.5 px-4"><StatusBadge status={item.complianceStatus} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
