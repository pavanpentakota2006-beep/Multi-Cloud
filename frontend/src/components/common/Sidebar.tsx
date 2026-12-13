import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  Boxes,
  Cloud,
  DollarSign,
  FileBarChart2,
  Flame,
  LayoutDashboard,
  ScrollText,
  Server,
  Settings,
  ShieldAlert,
  Sparkles,
  X,
} from 'lucide-react';
import { cn } from '../../utils/format';

interface SidebarProps {
  mobileOpen: boolean;
  onCloseMobile: () => void;
}

const NAV_GROUPS = [
  {
    label: 'Observability',
    items: [
      { to: '/', label: 'Overview', icon: LayoutDashboard },
      { to: '/monitoring', label: 'Live Monitoring', icon: Activity },
      { to: '/resources', label: 'Resources', icon: Server },
      { to: '/kubernetes', label: 'Kubernetes', icon: Boxes },
      { to: '/logs', label: 'Log Analytics', icon: ScrollText },
    ],
  },
  {
    label: 'FinOps & Intelligence',
    items: [
      { to: '/costs', label: 'Cost Analytics', icon: DollarSign },
      { to: '/ai-insights', label: 'AI Copilot & Insights', icon: Sparkles },
      { to: '/reports', label: 'Reports & Exports', icon: FileBarChart2 },
    ],
  },
  {
    label: 'Operations & SecOps',
    items: [
      { to: '/alerts', label: 'Alert Center', icon: AlertTriangle },
      { to: '/incidents', label: 'Incidents', icon: Flame },
      { to: '/security', label: 'Security Center', icon: ShieldAlert },
      { to: '/providers', label: 'Cloud Providers', icon: Cloud },
      { to: '/settings', label: 'Settings & RBAC', icon: Settings },
    ],
  },
];

export const Sidebar: React.FC<SidebarProps> = ({ mobileOpen, onCloseMobile }) => {
  const navContent = (
    <div className="flex flex-col h-full">
      <div className="h-16 px-4 flex items-center justify-between border-b border-border">
        <div className="flex items-center gap-2.5">
          <img src="/logo.svg" alt="CloudPulse AI" className="h-8 w-8" />
          <div>
            <div className="text-sm font-bold tracking-tight text-foreground">CloudPulse AI</div>
            <div className="flex items-center gap-1.5 text-[10px] text-emerald-400 font-medium">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" />
              System Online
            </div>
          </div>
        </div>
        <button
          onClick={onCloseMobile}
          className="lg:hidden p-1.5 rounded-md text-muted hover:text-foreground"
          aria-label="Close navigation"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {NAV_GROUPS.map((group) => (
          <div key={group.label}>
            <div className="px-3 mb-1.5 text-[10px] font-semibold uppercase tracking-wider text-muted">
              {group.label}
            </div>
            <div className="space-y-0.5">
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/'}
                    onClick={onCloseMobile}
                    className={({ isActive }) =>
                      cn(
                        'flex items-center gap-2.5 px-3 py-2 rounded-lg text-[13px] font-medium transition-colors',
                        isActive
                          ? 'bg-cyan-500/15 text-cyan-400 border border-cyan-500/25'
                          : 'text-muted hover:text-foreground hover:bg-elevated/70 border border-transparent'
                      )
                    }
                  >
                    <Icon className="h-4 w-4 shrink-0" />
                    <span className="truncate">{item.label}</span>
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="p-3 border-t border-border">
        <div className="rounded-lg bg-elevated/80 p-3 text-[11px] space-y-1">
          <div className="font-semibold text-foreground">Multi-Cloud Coverage</div>
          <div className="flex items-center justify-between text-muted">
            <span>AWS • Azure • GCP</span>
            <span className="text-cyan-400 font-mono">v1.0</span>
          </div>
        </div>
      </div>
    </div>
  );

  return (
    <>
      <aside className="hidden lg:flex lg:w-64 lg:flex-col lg:fixed lg:inset-y-0 bg-surface border-r border-border z-30">
        {navContent}
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div className="fixed inset-0 bg-black/60" onClick={onCloseMobile} />
          <aside className="relative w-64 max-w-full bg-surface border-r border-border z-10">
            {navContent}
          </aside>
        </div>
      )}
    </>
  );
};
