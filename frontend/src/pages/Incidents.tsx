import React, { useEffect, useState } from 'react';
import { Flame, Plus } from 'lucide-react';
import { platformService } from '../services/platformService';
import type { CloudProvider, Incident } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatTimestamp } from '../utils/format';

export const Incidents: React.FC = () => {
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    title: '',
    description: '',
    priority: 'P2',
    provider: 'AWS' as CloudProvider,
    resourceId: '',
  });

  const load = () => {
    setLoading(true);
    platformService
      .listIncidents()
      .then(setIncidents)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    await platformService.createIncident(form);
    setModalOpen(false);
    setForm({ title: '', description: '', priority: 'P2', provider: 'AWS', resourceId: '' });
    load();
  };

  const handleStatusChange = async (id: number, status: string) => {
    await platformService.updateIncident(id, { status });
    load();
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Incident Management</h1>
          <p className="text-xs text-muted mt-0.5">
            Track, prioritize, and resolve production incidents with AI-assisted triage context
          </p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
        >
          <Plus className="h-4 w-4" /> Declare Incident
        </button>
      </div>

      <div className="space-y-3">
        {incidents.map((inc) => (
          <div key={inc.id} className="card-panel p-5 space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="space-y-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <Flame className="h-4 w-4 text-rose-400" />
                  <StatusBadge status={inc.priority} />
                  <StatusBadge status={inc.status} />
                  {inc.provider && <StatusBadge status={inc.provider} />}
                  <h3 className="text-sm font-bold">{inc.title}</h3>
                </div>
                <p className="text-xs text-muted">{inc.description}</p>
              </div>

              <select
                value={inc.status}
                onChange={(e) => handleStatusChange(inc.id, e.target.value)}
                className="px-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground"
              >
                <option value="OPEN">OPEN</option>
                <option value="INVESTIGATING">INVESTIGATING</option>
                <option value="MITIGATED">MITIGATED</option>
                <option value="RESOLVED">RESOLVED</option>
              </select>
            </div>

            {inc.aiSummary && (
              <div className="p-3 rounded-lg bg-cyan-500/5 border border-cyan-500/20 text-xs text-muted">
                <strong className="text-cyan-400">AI Triage Note:</strong> {inc.aiSummary}
              </div>
            )}

            <div className="flex flex-wrap gap-4 text-[11px] text-muted">
              <span>Resource: <code className="font-mono">{inc.resourceId || 'Multi-resource'}</code></span>
              <span>Created by: {inc.createdBy || 'System'}</span>
              <span>Opened: {formatTimestamp(inc.createdAt)}</span>
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form onSubmit={handleCreate} className="card-panel w-full max-w-md p-6 space-y-4 text-xs">
            <h2 className="text-base font-bold">Declare Infrastructure Incident</h2>
            <div>
              <label className="block text-muted mb-1">Incident Title</label>
              <input
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-muted mb-1">Priority</label>
                <select
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="P1">P1 - Critical</option>
                  <option value="P2">P2 - High</option>
                  <option value="P3">P3 - Medium</option>
                  <option value="P4">P4 - Low</option>
                </select>
              </div>
              <div>
                <label className="block text-muted mb-1">Provider</label>
                <select
                  value={form.provider}
                  onChange={(e) => setForm({ ...form, provider: e.target.value as CloudProvider })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="AWS">AWS</option>
                  <option value="AZURE">Azure</option>
                  <option value="GCP">GCP</option>
                </select>
              </div>
            </div>
            <div>
              <label className="block text-muted mb-1">Affected Resource ID (optional)</label>
              <input
                value={form.resourceId}
                onChange={(e) => setForm({ ...form, resourceId: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
              />
            </div>
            <div>
              <label className="block text-muted mb-1">Description</label>
              <textarea
                rows={3}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setModalOpen(false)} className="px-4 py-2 rounded-lg border border-border">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-lg bg-cyan-500 text-slate-950 font-semibold">
                Create Incident
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
