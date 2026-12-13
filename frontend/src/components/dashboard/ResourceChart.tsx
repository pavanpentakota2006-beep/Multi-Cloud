import React from 'react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { TimeSeriesBucket } from '../../types';
import { formatShortTime } from '../../utils/format';

interface ResourceChartProps {
  data: TimeSeriesBucket[];
  title?: string;
}

export const ResourceChart: React.FC<ResourceChartProps> = ({
  data,
  title = 'Multi-Cloud CPU & Memory Utilization (%)',
}) => {
  const formatted = data.map((d) => ({
    ...d,
    label: formatShortTime(d.timestamp),
  }));

  return (
    <div className="card-panel p-5">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-sm font-semibold text-foreground">{title}</h3>
        <span className="text-[11px] text-muted">Time-series telemetry</span>
      </div>

      {formatted.length === 0 ? (
        <div className="h-64 flex items-center justify-center text-xs text-muted">
          No telemetry points available for the selected range.
        </div>
      ) : (
        <div className="h-64 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={formatted}>
              <defs>
                <linearGradient id="cpuGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#22d3ee" stopOpacity={0.35} />
                  <stop offset="95%" stopColor="#22d3ee" stopOpacity={0.0} />
                </linearGradient>
                <linearGradient id="memGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#a78bfa" stopOpacity={0.3} />
                  <stop offset="95%" stopColor="#a78bfa" stopOpacity={0.0} />
                </linearGradient>
              </defs>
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
              <Area
                type="monotone"
                dataKey="avgCpu"
                name="Avg CPU %"
                stroke="#22d3ee"
                strokeWidth={2}
                fill="url(#cpuGrad)"
                connectNulls={false}
              />
              <Area
                type="monotone"
                dataKey="avgMemory"
                name="Avg Memory %"
                stroke="#a78bfa"
                strokeWidth={2}
                fill="url(#memGrad)"
                connectNulls={false}
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
};
