import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Lock, Mail, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/api';

const DEMO_ACCOUNTS = [
  { label: 'Admin', email: 'admin@cloudpulse.ai' },
  { label: 'DevOps', email: 'devops@cloudpulse.ai' },
  { label: 'Security', email: 'security@cloudpulse.ai' },
  { label: 'Viewer', email: 'viewer@cloudpulse.ai' },
];

export const Login: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('admin@cloudpulse.ai');
  const [password, setPassword] = useState('CloudPulse#2026');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const quickLogin = async (demoEmail: string) => {
    setEmail(demoEmail);
    setPassword('CloudPulse#2026');
    setError(null);
    setSubmitting(true);
    try {
      await login(demoEmail, 'CloudPulse#2026');
      navigate('/');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-canvas flex items-center justify-center p-4">
      <div className="w-full max-w-md card-panel p-8 space-y-6 shadow-2xl">
        <div className="flex items-center gap-3">
          <img src="/logo.svg" alt="CloudPulse AI" className="h-10 w-10" />
          <div>
            <h1 className="text-xl font-bold text-foreground">CloudPulse AI</h1>
            <p className="text-xs text-muted">Multi-Cloud Infrastructure Intelligence</p>
          </div>
        </div>

        {error && (
          <div className="p-3 rounded-lg border border-rose-500/30 bg-rose-500/10 text-xs text-rose-400">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-muted mb-1.5">Work Email</label>
            <div className="relative">
              <Mail className="h-4 w-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full pl-9 pr-3 py-2 text-sm rounded-lg bg-elevated border border-border text-foreground focus:outline-none focus:border-cyan-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-muted mb-1.5">Password</label>
            <div className="relative">
              <Lock className="h-4 w-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full pl-9 pr-3 py-2 text-sm rounded-lg bg-elevated border border-border text-foreground focus:outline-none focus:border-cyan-500"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full py-2.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-semibold text-sm transition disabled:opacity-60"
          >
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="pt-4 border-t border-border space-y-2.5">
          <div className="flex items-center gap-1.5 text-[11px] font-medium text-muted">
            <ShieldCheck className="h-3.5 w-3.5 text-cyan-400" />
            <span>Demo RBAC Quick Access (demo mode)</span>
          </div>
          <div className="grid grid-cols-2 gap-2">
            {DEMO_ACCOUNTS.map((acc) => (
              <button
                key={acc.email}
                type="button"
                disabled={submitting}
                onClick={() => quickLogin(acc.email)}
                className="px-3 py-1.5 rounded-lg border border-border bg-elevated/60 hover:border-cyan-500/40 text-xs font-medium text-foreground transition text-left"
              >
                {acc.label} <span className="text-[10px] text-muted block truncate">{acc.email}</span>
              </button>
            ))}
          </div>
        </div>

        <p className="text-xs text-center text-muted">
          New organization?{' '}
          <Link to="/register" className="text-cyan-400 hover:underline font-medium">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
};
