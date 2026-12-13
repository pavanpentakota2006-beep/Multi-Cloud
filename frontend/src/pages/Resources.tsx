import React, { useEffect, useState } from 'react';
import { Server } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { cloudService } from '../services/cloudService';
import { monitoringService } from '../services/monitoringService';
import type { CloudResource, MetricPoint } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { EmptyState } from '../components/common/EmptyState';
import { formatCurrency, formatMetric } from '../utils/format';

export const Resources: React.FC = () => {
  const { provider, searchQuery } = useFilters();
  const [resources, setResources] = useState<CloudResource[]>([]);
  const [metricsMap, setMetricsMap] = useState<Record<string, MetricPoint>>({});
  const [category, setCategory] = useState<string>('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    Promise.all([
      cloudService.listResources({ provider, category: category || undefined, q: searchQuery || undefined }),
      monitoringService.getMetrics({ provider }),
    ])
      .then(([resList, metricsRes]) => {
        setResources(resList);
        const map: Record<string, MetricPoint> = {};
        metricsRes.latest.forEach((m) => {
          map[m.resourceId] = m;
        });
        setMetricsMap(map);
      })
      .finally(() => setLoading(false));
  }, [provider, category, searchQuery]);

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Multi-Cloud Resource Inventory</h1>
          <p className="text-xs text-muted mt-0.5">
            Discovered compute, storage, database, and Kubernetes resources (missing telemetry shown as N/A)
          </p>
        </div>

        <select
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
        >
          <option value="">All Categories</option>
          <option value="COMPUTE">Compute</option>
          <option value="DATABASE">Database</option>
          <option value="STORAGE">Storage</option>
          <option value="KUBERNETES">Kubernetes</option>
        </select>
      </div>

      {resources.length === 0 ? (
        <EmptyState
          title="No matching resources"
          description="Try clearing the search query or selecting a different cloud provider."
        />
      ) : (
        <div className="card-panel overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
                <tr>
                  <th className="py-3 px-4">Resource</th>
                  <th className="py-3 px-4">Cloud</th>
                  <th className="py-3 px-4">Type</th>
                  <th className="py-3 px-4">Region</th>
                  <th className="py-3 px-4">CPU</th>
                  <th className="py-3 px-4">Memory</th>
                  <th className="py-3 px-4">Est. Cost</th>
                  <th className="py-3 px-4">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {resources.map((r) => {
                  const m = metricsMap[r.resourceId];
                  return (
                    <tr key={r.id} className="hover:bg-elevated/40 transition-colors">
                      <td className="py-3 px-4">
                        <div className="flex items-center gap-2">
                          <Server className="h-4 w-4 text-cyan-400 shrink-0" />
                          <div>
                            <div className="font-semibold text-foreground">{r.name}</div>
                            <div className="text-[11px] font-mono text-muted">{r.resourceId}</div>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 px-4">
                        <StatusBadge status={r.provider} />
                      </td>
                      <td className="py-3 px-4">
                        <span className="font-medium">{r.resourceType}</span>
                        <div className="text-[10px] text-muted">{r.instanceSize || r.category}</div>
                      </td>
                      <td className="py-3 px-4 font-mono text-muted">{r.region}</td>
                      <td className="py-3 px-4 font-mono tabular-nums">{formatMetric(m?.cpuUsage)}</td>
                      <td className="py-3 px-4 font-mono tabular-nums">{formatMetric(m?.memoryUsage)}</td>
                      <td className="py-3 px-4 font-mono tabular-nums">{formatCurrency(r.monthlyCostEstimate)}</td>
                      <td className="py-3 px-4">
                        <StatusBadge status={r.status} />
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};
