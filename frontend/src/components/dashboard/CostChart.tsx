import React from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';

interface CostChartProps {
  spendByProvider: Record<string, number>;
}

const COLORS: Record<string, string> = {
  AWS: '#FF9900',
  AZURE: '#0078D4',
  GCP: '#38BDF8',
};

export const CostChart: React.FC<CostChartProps> = ({ spendByProvider }) => {
  const data = Object.entries(spendByProvider).map(([provider, amount]) => ({
    provider,
    amount,
  }));

  return (
    <div className="card-panel p-5">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-sm font-semibold text-foreground">30-Day Spend by Cloud (USD)</h3>
        <span className="text-[11px] text-muted">Multi-cloud FinOps</span>
      </div>
      <div className="h-64 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data}>
            <CartesianGrid strokeDasharray="3 3" stroke="rgba(148,163,184,0.12)" />
            <XAxis dataKey="provider" tick={{ fontSize: 12, fill: '#94a3b8' }} />
            <YAxis tick={{ fontSize: 11, fill: '#94a3b8' }} tickFormatter={(v) => `$${v}`} />
            <Tooltip
              formatter={(value: number) => [`$${value.toFixed(2)}`, 'Spend']}
              contentStyle={{
                backgroundColor: '#0d1322',
                border: '1px solid #1e293b',
                borderRadius: '8px',
                fontSize: '12px',
                color: '#f1f5f9',
              }}
            />
            <Bar dataKey="amount" radius={[6, 6, 0, 0]}>
              {data.map((entry) => (
                <Cell key={entry.provider} fill={COLORS[entry.provider] || '#22d3ee'} />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
};
