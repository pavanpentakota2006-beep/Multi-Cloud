import React, { useEffect, useState } from 'react';
import {
  Bell,
  LogOut,
  Menu,
  Moon,
  Radio,
  Search,
  Sun,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { useFilters } from '../../context/FilterContext';
import { platformService } from '../../services/platformService';
import type { CloudProvider, NotificationItem } from '../../types';
import { StatusBadge } from './StatusBadge';
import { formatTimestamp } from '../../utils/format';

interface NavbarProps {
  onOpenMobile: () => void;
  wsConnected: boolean;
}

export const Navbar: React.FC<NavbarProps> = ({ onOpenMobile, wsConnected }) => {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const { provider, setProvider, hours, setHours, searchQuery, setSearchQuery } = useFilters();
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);

  useEffect(() => {
    platformService.listNotifications().then(setNotifications).catch(() => {});
  }, []);

  const unreadCount = notifications.filter((n) => !n.readStatus).length;

  const handleMarkAllRead = async () => {
    await platformService.markAllNotificationsRead();
    setNotifications((prev) => prev.map((n) => ({ ...n, readStatus: true })));
  };

  return (
    <header className="sticky top-0 z-20 h-16 bg-surface/90 backdrop-blur border-b border-border px-4 lg:px-6 flex items-center justify-between gap-3">
      <div className="flex items-center gap-3 flex-1 min-w-0">
        <button
          onClick={onOpenMobile}
          className="lg:hidden p-2 rounded-lg border border-border text-muted hover:text-foreground"
          aria-label="Open menu"
        >
          <Menu className="h-4 w-4" />
        </button>

        <div className="relative max-w-xs w-full hidden sm:block">
          <Search className="h-3.5 w-3.5 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search resources, alerts, logs..."
            className="w-full pl-8 pr-3 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground placeholder:text-muted focus:outline-none focus:border-cyan-500"
          />
        </div>

        <div className="flex items-center gap-2">
          <select
            aria-label="Filter by cloud provider"
            value={provider || ''}
            onChange={(e) => setProvider((e.target.value || undefined) as CloudProvider | undefined)}
            className="px-2.5 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground focus:outline-none focus:border-cyan-500"
          >
            <option value="">All Clouds</option>
            <option value="AWS">AWS</option>
            <option value="AZURE">Azure</option>
            <option value="GCP">GCP</option>
          </select>

          <select
            aria-label="Time range"
            value={hours}
            onChange={(e) => setHours(Number(e.target.value))}
            className="px-2.5 py-1.5 text-xs rounded-lg bg-elevated border border-border text-foreground focus:outline-none focus:border-cyan-500 hidden md:block"
          >
            <option value={1}>Last 1H</option>
            <option value={6}>Last 6H</option>
            <option value={24}>Last 24H</option>
            <option value={168}>Last 7D</option>
          </select>
        </div>
      </div>

      <div className="flex items-center gap-2">
        <div
          className="hidden md:flex items-center gap-1.5 px-2.5 py-1 rounded-full border border-border bg-elevated/70 text-[11px]"
          title={wsConnected ? 'WebSocket live stream active' : 'Polling telemetry mode'}
        >
          <Radio className={`h-3 w-3 ${wsConnected ? 'text-emerald-400 animate-pulse' : 'text-amber-400'}`} />
          <span className="text-muted">{wsConnected ? 'Live WS' : 'Sync'}</span>
        </div>

        <button
          onClick={toggleTheme}
          className="p-2 rounded-lg border border-border bg-elevated/60 text-muted hover:text-foreground transition"
          aria-label="Toggle theme"
          title="Switch light/dark theme"
        >
          {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </button>

        <div className="relative">
          <button
            onClick={() => setNotifOpen((o) => !o)}
            className="relative p-2 rounded-lg border border-border bg-elevated/60 text-muted hover:text-foreground transition"
            aria-label="Notifications"
          >
            <Bell className="h-4 w-4" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 h-4 min-w-[16px] px-1 rounded-full bg-rose-500 text-white text-[10px] font-bold flex items-center justify-center">
                {unreadCount}
              </span>
            )}
          </button>

          {notifOpen && (
            <div className="absolute right-0 mt-2 w-80 card-panel shadow-2xl p-3 z-50 space-y-2">
              <div className="flex items-center justify-between pb-2 border-b border-border">
                <span className="text-xs font-semibold">Notifications</span>
                {unreadCount > 0 && (
                  <button
                    onClick={handleMarkAllRead}
                    className="text-[11px] text-cyan-400 hover:underline"
                  >
                    Mark all read
                  </button>
                )}
              </div>
              <div className="max-h-64 overflow-y-auto space-y-2">
                {notifications.length === 0 ? (
                  <p className="text-xs text-muted py-4 text-center">No notifications yet.</p>
                ) : (
                  notifications.slice(0, 8).map((n) => (
                    <div
                      key={n.id}
                      className={`p-2 rounded-lg text-xs border ${
                        n.readStatus ? 'border-border/50 opacity-70' : 'border-cyan-500/30 bg-cyan-500/5'
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold truncate">{n.title}</span>
                        <StatusBadge status={n.severity} />
                      </div>
                      <p className="text-muted mt-1 leading-snug">{n.message}</p>
                      <div className="text-[10px] text-muted mt-1">{formatTimestamp(n.createdAt)}</div>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </div>

        {user && (
          <div className="hidden sm:flex items-center gap-2 pl-2 border-l border-border">
            <div className="text-right">
              <div className="text-xs font-semibold leading-none">{user.name}</div>
              <div className="text-[10px] text-cyan-400 font-medium mt-0.5">{user.role}</div>
            </div>
            <button
              onClick={logout}
              className="p-2 rounded-lg border border-border text-muted hover:text-rose-400 hover:border-rose-500/40 transition"
              aria-label="Sign out"
              title="Sign out"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        )}
      </div>
    </header>
  );
};
