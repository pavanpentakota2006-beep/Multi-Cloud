import React, { useEffect, useState } from 'react';
import { Check, CheckCheck, Plus, Trash2 } from 'lucide-react';
import { useFilters } from '../context/FilterContext';
import { alertService } from '../services/alertService';
import type { Alert, AlertRule, CloudProvider } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatTimestamp } from '../utils/format';

export const Alerts: React.FC = () => {
  const { provider } = useFilters();
  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [rules, setRules] = useState<AlertRule[]>([]);
  const [loading, setLoading] = useState(true);
  const [ruleModal, setRuleModal] = useState(false);
  const [ruleForm, setRuleForm] = useState({
    name: '',
    provider: '' as '' | CloudProvider,
    metric: 'CPU',
    operator: '>',
    threshold: 85,
    severity: 'CRITICAL',
    notifyEmail: false,
  });

  const load = () => {
    setLoading(true);
    Promise.all([alertService.listAlerts({ provider }), alertService.listRules()])
      .then(([a, r]) => {
        setAlerts(a);
        setRules(r);
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, [provider]);

  const handleAck = async (id: number) => {
    await alertService.acknowledgeAlert(id);
    load();
  };

  const handleResolve = async (id: number) => {
    await alertService.resolveAlert(id);
    load();
  };

  const handleCreateRule = async (e: React.FormEvent) => {
    e.preventDefault();
    await alertService.createRule({
      ...ruleForm,
      provider: ruleForm.provider || null,
      threshold: Number(ruleForm.threshold),
    });
    setRuleModal(false);
    setRuleForm({ name: '', provider: '', metric: 'CPU', operator: '>', threshold: 85, severity: 'CRITICAL', notifyEmail: false });
    load();
  };

  const handleDeleteRule = async (id: number) => {
    await alertService.deleteRule(id);
    load();
  };

  if (loading) return <LoadingSkeleton />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Intelligent Alert Center</h1>
          <p className="text-xs text-muted mt-0.5">
            Threshold alert lifecycle, automatic deduplication counters, and custom multi-cloud alert rules
          </p>
        </div>
        <button
          onClick={() => setRuleModal(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
        >
          <Plus className="h-4 w-4" /> New Alert Rule
        </button>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border flex items-center justify-between">
          <h3 className="text-sm font-semibold">Alert Feed ({alerts.length})</h3>
          <span className="text-[11px] text-muted">Repeated breaches increment occurrence count automatically</span>
        </div>
        <div className="divide-y divide-border">
          {alerts.map((alert) => (
            <div key={alert.id} className="p-4 flex flex-wrap items-center justify-between gap-4 hover:bg-elevated/40">
              <div className="space-y-1 min-w-0 flex-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <StatusBadge status={alert.severity} />
                  <StatusBadge status={alert.status} />
                  <StatusBadge status={alert.provider} />
                  <span className="text-xs font-semibold">{alert.resourceName}</span>
                  <span className="px-2 py-0.5 rounded bg-elevated text-[10px] font-mono text-cyan-400">
                    {alert.occurrenceCount}x occurrences
                  </span>
                </div>
                <p className="text-xs text-foreground">{alert.message}</p>
                <div className="text-[11px] text-muted">
                  First seen {formatTimestamp(alert.firstSeenAt)} • Last seen {formatTimestamp(alert.lastSeenAt)}
                  {alert.acknowledgedBy ? ` • Ack by ${alert.acknowledgedBy}` : ''}
                </div>
              </div>

              <div className="flex items-center gap-2">
                {alert.status === 'OPEN' && (
                  <button
                    onClick={() => handleAck(alert.id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-sky-500/40 bg-sky-500/10 text-sky-400 text-xs font-medium hover:bg-sky-500/20"
                  >
                    <Check className="h-3.5 w-3.5" /> Acknowledge
                  </button>
                )}
                {alert.status !== 'RESOLVED' && (
                  <button
                    onClick={() => handleResolve(alert.id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/10 text-emerald-400 text-xs font-medium hover:bg-emerald-500/20"
                  >
                    <CheckCheck className="h-3.5 w-3.5" /> Resolve
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="card-panel overflow-hidden">
        <div className="px-5 py-3.5 border-b border-border">
          <h3 className="text-sm font-semibold">Configured Alert Rules ({rules.length})</h3>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
              <tr>
                <th className="py-2.5 px-4">Rule Name</th>
                <th className="py-2.5 px-4">Scope</th>
                <th className="py-2.5 px-4">Condition</th>
                <th className="py-2.5 px-4">Severity</th>
                <th className="py-2.5 px-4">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {rules.map((r) => (
                <tr key={r.id}>
                  <td className="py-2.5 px-4 font-semibold">{r.name}</td>
                  <td className="py-2.5 px-4">{r.provider || 'ALL CLOUDS'}</td>
                  <td className="py-2.5 px-4 font-mono">{r.metric} {r.operator} {r.threshold}</td>
                  <td className="py-2.5 px-4"><StatusBadge status={r.severity} /></td>
                  <td className="py-2.5 px-4">
                    <button
                      onClick={() => handleDeleteRule(r.id)}
                      className="p-1 text-muted hover:text-rose-400"
                      title="Delete rule"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {ruleModal && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form onSubmit={handleCreateRule} className="card-panel w-full max-w-md p-6 space-y-4 text-xs">
            <h2 className="text-base font-bold">Create Custom Alert Rule</h2>
            <div>
              <label className="block text-muted mb-1">Rule Name</label>
              <input
                required
                value={ruleForm.name}
                onChange={(e) => setRuleForm({ ...ruleForm, name: e.target.value })}
                placeholder="e.g. Production Latency Spike"
                className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-muted mb-1">Metric</label>
                <select
                  value={ruleForm.metric}
                  onChange={(e) => setRuleForm({ ...ruleForm, metric: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="CPU">CPU (%)</option>
                  <option value="MEMORY">MEMORY (%)</option>
                  <option value="DISK">DISK (%)</option>
                  <option value="NETWORK_IN">NETWORK_IN (Mbps)</option>
                  <option value="LATENCY">LATENCY (ms)</option>
                </select>
              </div>
              <div>
                <label className="block text-muted mb-1">Cloud Scope</label>
                <select
                  value={ruleForm.provider}
                  onChange={(e) => setRuleForm({ ...ruleForm, provider: e.target.value as '' | CloudProvider })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="">All Clouds</option>
                  <option value="AWS">AWS</option>
                  <option value="AZURE">Azure</option>
                  <option value="GCP">GCP</option>
                </select>
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block text-muted mb-1">Operator</label>
                <select
                  value={ruleForm.operator}
                  onChange={(e) => setRuleForm({ ...ruleForm, operator: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value=">">&gt;</option>
                  <option value=">=">&gt;=</option>
                  <option value="<">&lt;</option>
                  <option value="<=">&lt;=</option>
                </select>
              </div>
              <div>
                <label className="block text-muted mb-1">Threshold</label>
                <input
                  type="number"
                  required
                  value={ruleForm.threshold}
                  onChange={(e) => setRuleForm({ ...ruleForm, threshold: Number(e.target.value) })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                />
              </div>
              <div>
                <label className="block text-muted mb-1">Severity</label>
                <select
                  value={ruleForm.severity}
                  onChange={(e) => setRuleForm({ ...ruleForm, severity: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                >
                  <option value="CRITICAL">CRITICAL</option>
                  <option value="WARNING">WARNING</option>
                  <option value="INFO">INFO</option>
                </select>
              </div>
            </div>
            <label className="flex items-center gap-2 text-muted">
              <input
                type="checkbox"
                checked={ruleForm.notifyEmail}
                onChange={(e) => setRuleForm({ ...ruleForm, notifyEmail: e.target.checked })}
              />
              Send SMTP email notifications when triggered
            </label>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setRuleModal(false)} className="px-4 py-2 rounded-lg border border-border">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-lg bg-cyan-500 text-slate-950 font-semibold">
                Create Rule
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
