import React, { useEffect, useState } from 'react';
import { Boxes, Plus, RefreshCw } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { platformService } from '../services/platformService';
import { extractErrorMessage } from '../services/api';
import type { CloudProvider, KubernetesCluster } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatMetric } from '../utils/format';

interface WorkloadRow {
  namespace: string;
  deploymentName: string;
  desiredReplicas: number;
  readyReplicas: number;
  cpuRequest: string;
  memoryRequest: string;
  restarts24h: number;
  status: string;
}

export const Kubernetes: React.FC = () => {
  const { provider } = useFilters();
  const [clusters, setClusters] = useState<KubernetesCluster[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [workloads, setWorkloads] = useState<WorkloadRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState({
    clusterName: '',
    provider: 'AWS' as CloudProvider,
    region: 'us-east-1',
    apiServerUrl: '',
    bearerToken: '',
  });

  const load = () => {
    setLoading(true);
    platformService
      .listClusters(provider)
      .then((list) => {
        setClusters(list);
        if (list.length > 0) {
          setSelectedId(list[0].id);
        }
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider]);

  useEffect(() => {
    if (selectedId !== null) {
      platformService.getClusterWorkloads(selectedId).then(setWorkloads);
    }
  }, [selectedId]);

  const handleSync = async () => {
    setSyncing(true);
    try {
      await platformService.syncClusters();
      load();
    } finally {
      setSyncing(false);
    }
  };

  const handleConnectLive = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await platformService.connectLiveCluster(form);
      setModalOpen(false);
      setForm({ clusterName: '', provider: 'AWS', region: 'us-east-1', apiServerUrl: '', bearerToken: '' });
      load();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Kubernetes Multi-Cluster Monitoring</h1>
          <p className="text-xs text-muted mt-0.5">
            Unified Amazon EKS, Azure AKS, Google GKE, and live Kubernetes API server monitoring
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleSync}
            disabled={syncing}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-border bg-elevated hover:border-cyan-500/40 text-xs font-medium transition"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${syncing ? 'animate-spin' : ''}`} /> Sync EKS
          </button>
          <button
            onClick={() => {
              setError(null);
              setModalOpen(true);
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
          >
            <Plus className="h-3.5 w-3.5" /> Connect Live K8s API
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {clusters.map((c) => (
          <button
            key={c.id}
            onClick={() => setSelectedId(c.id)}
            className={`card-panel p-5 text-left space-y-3 transition ${
              selectedId === c.id ? 'border-cyan-500 ring-1 ring-cyan-500/30' : 'hover:border-cyan-500/30'
            }`}
          >
            <div className="flex items-start justify-between gap-2">
              <div className="flex items-center gap-2">
                <Boxes className="h-5 w-5 text-cyan-400" />
                <div>
                  <div className="text-sm font-bold">{c.clusterName}</div>
                  <div className="text-[11px] text-muted">{c.region} • v{c.kubernetesVersion}</div>
                </div>
              </div>
              <StatusBadge status={c.status} />
            </div>

            <div className="flex items-center gap-2">
              <StatusBadge status={c.provider} />
              <StatusBadge status={c.dataSource} />
            </div>

            <div className="grid grid-cols-3 gap-2 pt-2 border-t border-border text-xs">
              <div>
                <div className="text-muted text-[10px]">Nodes</div>
                <div className="font-bold tabular-nums">{c.readyNodes}/{c.nodeCount}</div>
              </div>
              <div>
                <div className="text-muted text-[10px]">Pods</div>
                <div className="font-bold tabular-nums">{c.runningPods}/{c.podCount}</div>
              </div>
              <div>
                <div className="text-muted text-[10px]">CPU / RAM</div>
                <div className="font-bold tabular-nums">
                  {formatMetric(c.cpuUtilization, '%', 0)} / {formatMetric(c.memoryUtilization, '%', 0)}
                </div>
              </div>
            </div>
          </button>
        ))}
      </div>

      {workloads.length > 0 && (
        <div className="card-panel overflow-hidden">
          <div className="px-5 py-3.5 border-b border-border">
            <h3 className="text-sm font-semibold">Cluster Workloads & Deployments</h3>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
                <tr>
                  <th className="py-2.5 px-4">Namespace</th>
                  <th className="py-2.5 px-4">Deployment</th>
                  <th className="py-2.5 px-4">Replicas</th>
                  <th className="py-2.5 px-4">Requests (CPU / Mem)</th>
                  <th className="py-2.5 px-4">Restarts (24h)</th>
                  <th className="py-2.5 px-4">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {workloads.map((w) => (
                  <tr key={`${w.namespace}-${w.deploymentName}`} className="hover:bg-elevated/40">
                    <td className="py-2.5 px-4 font-mono text-muted">{w.namespace}</td>
                    <td className="py-2.5 px-4 font-semibold">{w.deploymentName}</td>
                    <td className="py-2.5 px-4 font-mono">{w.readyReplicas}/{w.desiredReplicas}</td>
                    <td className="py-2.5 px-4 font-mono">{w.cpuRequest} / {w.memoryRequest}</td>
                    <td className={`py-2.5 px-4 font-mono ${w.restarts24h > 0 ? 'text-amber-400 font-bold' : ''}`}>
                      {w.restarts24h}
                    </td>
                    <td className="py-2.5 px-4"><StatusBadge status={w.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form onSubmit={handleConnectLive} className="card-panel w-full max-w-md p-6 space-y-4 text-xs">
            <h2 className="text-base font-bold">Connect Live Kubernetes API Server</h2>
            {error && (
              <div className="p-2.5 rounded-lg border border-rose-500/30 bg-rose-500/10 text-rose-400">{error}</div>
            )}
            <input
              required
              placeholder="Cluster Name"
              value={form.clusterName}
              onChange={(e) => setForm({ ...form, clusterName: e.target.value })}
              className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
            />
            <div className="grid grid-cols-2 gap-3">
              <select
                value={form.provider}
                onChange={(e) => setForm({ ...form, provider: e.target.value as CloudProvider })}
                className="px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              >
                <option value="AWS">AWS (EKS)</option>
                <option value="AZURE">Azure (AKS)</option>
                <option value="GCP">GCP (GKE)</option>
              </select>
              <input
                value={form.region}
                onChange={(e) => setForm({ ...form, region: e.target.value })}
                placeholder="Region"
                className="px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              />
            </div>
            <input
              required
              placeholder="https://k8s-api.example.com:6443"
              value={form.apiServerUrl}
              onChange={(e) => setForm({ ...form, apiServerUrl: e.target.value })}
              className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
            />
            <textarea
              required
              rows={3}
              placeholder="Read-only ServiceAccount Bearer Token"
              value={form.bearerToken}
              onChange={(e) => setForm({ ...form, bearerToken: e.target.value })}
              className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setModalOpen(false)} className="px-4 py-2 rounded-lg border border-border">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-lg bg-cyan-500 text-slate-950 font-semibold">
                Connect Cluster
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
