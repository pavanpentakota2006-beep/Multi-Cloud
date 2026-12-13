import React, { useEffect, useState } from 'react';
import { History, Shield, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { authService } from '../services/authService';
import { platformService } from '../services/platformService';
import type { AuditLogItem, UserRole, UserSummary } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { formatTimestamp } from '../utils/format';

export const Settings: React.FC = () => {
  const { user } = useAuth();
  const [users, setUsers] = useState<UserSummary[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogItem[]>([]);

  useEffect(() => {
    if (user?.role === 'ADMIN') {
      authService.listUsers().then(setUsers).catch(() => {});
    }
    if (user?.role && ['ADMIN', 'DEVOPS', 'SECURITY_ANALYST'].includes(user.role)) {
      platformService.listAuditLogs().then(setAuditLogs).catch(() => {});
    }
  }, [user]);

  const handleRoleChange = async (id: number, role: UserRole) => {
    const updated = await authService.updateUser(id, { role });
    setUsers((prev) => prev.map((u) => (u.id === id ? updated : u)));
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold">Settings, RBAC & Audit Logs</h1>
        <p className="text-xs text-muted mt-0.5">
          Organization profile, multi-user role-based access control, and immutable audit trail
        </p>
      </div>

      {user && (
        <div className="card-panel p-5 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-cyan-500/10 border border-cyan-500/20">
              <Shield className="h-5 w-5 text-cyan-400" />
            </div>
            <div>
              <div className="text-sm font-bold">{user.name}</div>
              <div className="text-xs text-muted">{user.email} • {user.organizationName}</div>
            </div>
          </div>
          <StatusBadge status={user.role} />
        </div>
      )}

      {user?.role === 'ADMIN' && (
        <div className="card-panel overflow-hidden">
          <div className="px-5 py-3.5 border-b border-border flex items-center gap-2">
            <Users className="h-4 w-4 text-cyan-400" />
            <h3 className="text-sm font-semibold">Organization Members & RBAC Roles</h3>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-elevated/70 text-muted border-b border-border uppercase text-[11px]">
                <tr>
                  <th className="py-2.5 px-4">User</th>
                  <th className="py-2.5 px-4">Email</th>
                  <th className="py-2.5 px-4">Role</th>
                  <th className="py-2.5 px-4">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="py-2.5 px-4 font-semibold">{u.name}</td>
                    <td className="py-2.5 px-4 font-mono text-muted">{u.email}</td>
                    <td className="py-2.5 px-4">
                      <select
                        value={u.role}
                        onChange={(e) => handleRoleChange(u.id, e.target.value as UserRole)}
                        className="px-2.5 py-1 rounded bg-elevated border border-border text-foreground"
                      >
                        <option value="ADMIN">ADMIN</option>
                        <option value="DEVOPS">DEVOPS</option>
                        <option value="SECURITY_ANALYST">SECURITY_ANALYST</option>
                        <option value="VIEWER">VIEWER</option>
                      </select>
                    </td>
                    <td className="py-2.5 px-4">
                      <StatusBadge status={u.active ? 'HEALTHY' : 'DISCONNECTED'} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {auditLogs.length > 0 && (
        <div className="card-panel overflow-hidden">
          <div className="px-5 py-3.5 border-b border-border flex items-center gap-2">
            <History className="h-4 w-4 text-cyan-400" />
            <h3 className="text-sm font-semibold">Security & Operational Audit Logs</h3>
          </div>
          <div className="divide-y divide-border text-xs max-h-96 overflow-y-auto">
            {auditLogs.map((log) => (
              <div key={log.id} className="p-3.5 flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span className="font-mono font-semibold text-cyan-400">{log.action}</span>
                  <span className="text-muted mx-2">by {log.userEmail || 'system'}</span>
                  <span className="text-foreground">{log.details}</span>
                </div>
                <span className="text-[11px] text-muted">{formatTimestamp(log.createdAt)}</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
