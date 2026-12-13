import React, { useEffect, useState } from 'react';
import { Cloud, Plus, RefreshCw, ShieldAlert, Trash2 } from 'lucide-react';
import { cloudService, type ConnectAccountPayload } from '../services/cloudService';
import { extractErrorMessage } from '../services/api';
import type { CloudAccountSummary, CloudProvider } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { LoadingSkeleton } from '../components/common/Loading';
import { formatTimestamp } from '../utils/format';

export const CloudProviders: React.FC = () => {
  const [accounts, setAccounts] = useState<CloudAccountSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState<ConnectAccountPayload>({
    provider: 'AWS',
    accountName: '',
    externalAccountId: '',
    authMode: 'LIVE_API',
    region: 'us-east-1',
    awsAccessKeyId: '',
    awsSecretAccessKey: '',
    azureTenantId: '',
    azureClientId: '',
    azureClientSecret: '',
    gcpServiceAccountJson: '',
  });

  const load = () => {
    setLoading(true);
    cloudService
      .listAccounts()
      .then(setAccounts)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleConnect = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await cloudService.connectAccount(form);
      setModalOpen(false);
      load();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleSync = async (id: number) => {
    await cloudService.syncAccount(id);
    load();
  };

  const handleDisconnect = async (id: number) => {
    await cloudService.disconnectAccount(id);
    load();
  };

  if (loading) return <LoadingSkeleton rows={3} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Cloud Provider Connections</h1>
          <p className="text-xs text-muted mt-0.5">
            Unified CloudAdapter integrations with encrypted credential references and provider fault isolation
          </p>
        </div>
        <button
          onClick={() => {
            setError(null);
            setModalOpen(true);
          }}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 text-xs font-semibold transition"
        >
          <Plus className="h-4 w-4" /> Connect Cloud Account
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {accounts.map((acc) => (
          <div key={acc.id} className="card-panel p-5 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div className="flex items-center gap-2.5">
                <div className="p-2 rounded-lg bg-elevated border border-border">
                  <Cloud className="h-5 w-5 text-cyan-400" />
                </div>
                <div>
                  <h3 className="text-sm font-semibold">{acc.accountName}</h3>
                  <div className="text-[11px] text-muted font-mono">{acc.externalAccountId}</div>
                </div>
              </div>
              <StatusBadge status={acc.status} />
            </div>

            <div className="flex flex-wrap gap-1.5">
              <StatusBadge status={acc.provider} />
              <StatusBadge status={acc.authMode} />
            </div>

            <div className="text-xs space-y-1.5 bg-elevated/60 rounded-lg p-3 border border-border">
              <div className="flex justify-between">
                <span className="text-muted">Credential Ref:</span>
                <span className="font-mono text-[11px] truncate max-w-[170px]">{acc.credentialReference}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-muted">Regions:</span>
                <span>{acc.regions.join(', ') || 'default'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-muted">Discovered Resources:</span>
                <span className="font-semibold">{acc.resourceCount}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-muted">Last Sync:</span>
                <span>{formatTimestamp(acc.lastSyncedAt)}</span>
              </div>
            </div>

            {acc.lastError && (
              <div className="p-2.5 rounded-lg border border-rose-500/30 bg-rose-500/10 text-[11px] text-rose-400 flex items-start gap-2">
                <ShieldAlert className="h-4 w-4 shrink-0 mt-0.5" />
                <span>{acc.lastError}</span>
              </div>
            )}

            <div className="flex items-center gap-2 pt-1">
              <button
                onClick={() => handleSync(acc.id)}
                className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-lg border border-border bg-elevated hover:border-cyan-500/40 text-xs font-medium transition"
              >
                <RefreshCw className="h-3.5 w-3.5" /> Sync Now
              </button>
              <button
                onClick={() => handleDisconnect(acc.id)}
                className="p-1.5 rounded-lg border border-border text-muted hover:text-rose-400 hover:border-rose-500/40 transition"
                title="Disconnect account"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="card-panel w-full max-w-lg p-6 space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold">Connect Cloud Provider Account</h2>
              <button onClick={() => setModalOpen(false)} className="text-xs text-muted hover:text-foreground">
                Close
              </button>
            </div>

            {error && (
              <div className="p-3 rounded-lg border border-rose-500/30 bg-rose-500/10 text-xs text-rose-400">
                {error}
              </div>
            )}

            <form onSubmit={handleConnect} className="space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-muted mb-1">Provider</label>
                  <select
                    value={form.provider}
                    onChange={(e) => setForm({ ...form, provider: e.target.value as CloudProvider })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                  >
                    <option value="AWS">AWS</option>
                    <option value="AZURE">Microsoft Azure</option>
                    <option value="GCP">Google Cloud (GCP)</option>
                  </select>
                </div>
                <div>
                  <label className="block text-muted mb-1">Integration Mode</label>
                  <select
                    value={form.authMode}
                    onChange={(e) =>
                      setForm({ ...form, authMode: e.target.value as 'LIVE_API' | 'DEMO_SIMULATED' })
                    }
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                  >
                    <option value="LIVE_API">Live Authenticated API</option>
                    <option value="DEMO_SIMULATED">Simulated Demo Mode</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-muted mb-1">Account Display Name</label>
                  <input
                    required
                    value={form.accountName}
                    onChange={(e) => setForm({ ...form, accountName: e.target.value })}
                    placeholder="e.g. AWS Production"
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                  />
                </div>
                <div>
                  <label className="block text-muted mb-1">
                    {form.provider === 'AWS'
                      ? 'AWS Account ID'
                      : form.provider === 'AZURE'
                      ? 'Subscription UUID'
                      : 'GCP Project ID'}
                  </label>
                  <input
                    required
                    value={form.externalAccountId}
                    onChange={(e) => setForm({ ...form, externalAccountId: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground"
                  />
                </div>
              </div>

              {form.authMode === 'LIVE_API' && form.provider === 'AWS' && (
                <div className="space-y-3 pt-2 border-t border-border">
                  <div>
                    <label className="block text-muted mb-1">Read-Only IAM Access Key ID</label>
                    <input
                      required
                      value={form.awsAccessKeyId || ''}
                      onChange={(e) => setForm({ ...form, awsAccessKeyId: e.target.value })}
                      placeholder="AKIA..."
                      className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-muted mb-1">IAM Secret Access Key (Encrypted AES-256-GCM)</label>
                    <input
                      type="password"
                      required
                      value={form.awsSecretAccessKey || ''}
                      onChange={(e) => setForm({ ...form, awsSecretAccessKey: e.target.value })}
                      className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                    />
                  </div>
                </div>
              )}

              {form.authMode === 'LIVE_API' && form.provider === 'AZURE' && (
                <div className="space-y-3 pt-2 border-t border-border">
                  <input
                    required
                    placeholder="Tenant ID (UUID)"
                    value={form.azureTenantId || ''}
                    onChange={(e) => setForm({ ...form, azureTenantId: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                  />
                  <input
                    required
                    placeholder="Client ID (UUID)"
                    value={form.azureClientId || ''}
                    onChange={(e) => setForm({ ...form, azureClientId: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                  />
                  <input
                    type="password"
                    required
                    placeholder="Client Secret"
                    value={form.azureClientSecret || ''}
                    onChange={(e) => setForm({ ...form, azureClientSecret: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                  />
                </div>
              )}

              {form.authMode === 'LIVE_API' && form.provider === 'GCP' && (
                <div className="pt-2 border-t border-border">
                  <label className="block text-muted mb-1">Service Account JSON (Read-Only Monitoring Viewer)</label>
                  <textarea
                    required
                    rows={4}
                    value={form.gcpServiceAccountJson || ''}
                    onChange={(e) => setForm({ ...form, gcpServiceAccountJson: e.target.value })}
                    className="w-full px-3 py-2 rounded-lg bg-elevated border border-border text-foreground font-mono"
                  />
                </div>
              )}

              <div className="flex justify-end gap-2 pt-3">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="px-4 py-2 rounded-lg border border-border text-muted hover:text-foreground"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 rounded-lg bg-cyan-500 text-slate-950 font-semibold hover:bg-cyan-400"
                >
                  {submitting ? 'Validating Credentials...' : 'Validate & Connect'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
