import { api } from './api';
import type {
  ApiResponse,
  AuditLogItem,
  CloudProvider,
  CostForecastResponse,
  CostSummaryResponse,
  Incident,
  InfrastructureLog,
  KubernetesCluster,
  NotificationItem,
  SecurityFinding,
  SecuritySummaryResponse,
} from '../types';

export const platformService = {
  async getCostSummary(provider?: CloudProvider, days = 30): Promise<CostSummaryResponse> {
    const res = await api.get<ApiResponse<CostSummaryResponse>>('/costs/summary', {
      params: { provider, days },
    });
    return res.data.data;
  },

  async getCostForecast(provider?: CloudProvider, days = 30): Promise<CostForecastResponse> {
    const res = await api.get<ApiResponse<CostForecastResponse>>('/costs/forecast', {
      params: { provider, days },
    });
    return res.data.data;
  },

  async createBudget(payload: {
    name: string;
    provider: CloudProvider | null;
    amount: number;
    alertThresholdPercent: number;
  }) {
    const res = await api.post('/costs/budgets', payload);
    return res.data.data;
  },

  async listIncidents(status?: string): Promise<Incident[]> {
    const res = await api.get<ApiResponse<Incident[]>>('/incidents', { params: { status } });
    return res.data.data;
  },

  async createIncident(payload: {
    title: string;
    description: string;
    priority: string;
    provider?: CloudProvider | null;
    resourceId?: string;
  }): Promise<Incident> {
    const res = await api.post<ApiResponse<Incident>>('/incidents', payload);
    return res.data.data;
  },

  async updateIncident(id: number, payload: { status?: string; priority?: string }): Promise<Incident> {
    const res = await api.patch<ApiResponse<Incident>>(`/incidents/${id}`, payload);
    return res.data.data;
  },

  async getSecuritySummary(provider?: CloudProvider, severity?: string): Promise<SecuritySummaryResponse> {
    const res = await api.get<ApiResponse<SecuritySummaryResponse>>('/security/findings', {
      params: { provider, severity },
    });
    return res.data.data;
  },

  async updateFindingStatus(id: number, status: string): Promise<SecurityFinding> {
    const res = await api.patch<ApiResponse<SecurityFinding>>(`/security/findings/${id}/status`, { status });
    return res.data.data;
  },

  async listClusters(provider?: CloudProvider): Promise<KubernetesCluster[]> {
    const res = await api.get<ApiResponse<KubernetesCluster[]>>('/kubernetes/clusters', {
      params: { provider },
    });
    return res.data.data;
  },

  async syncClusters(): Promise<KubernetesCluster[]> {
    const res = await api.post<ApiResponse<KubernetesCluster[]>>('/kubernetes/clusters/sync');
    return res.data.data;
  },

  async connectLiveCluster(payload: {
    clusterName: string;
    provider: CloudProvider;
    region: string;
    apiServerUrl: string;
    bearerToken: string;
  }): Promise<KubernetesCluster> {
    const res = await api.post<ApiResponse<KubernetesCluster>>('/kubernetes/clusters/connect-live', payload);
    return res.data.data;
  },

  async getClusterWorkloads(id: number) {
    const res = await api.get(`/kubernetes/clusters/${id}/workloads`);
    return res.data.data;
  },

  async searchLogs(params?: {
    provider?: CloudProvider;
    level?: string;
    resourceId?: string;
    q?: string;
  }): Promise<InfrastructureLog[]> {
    const res = await api.get<ApiResponse<InfrastructureLog[]>>('/logs', { params });
    return res.data.data;
  },

  async syncLogs(): Promise<{ ingestedCount: number }> {
    const res = await api.post<ApiResponse<{ ingestedCount: number }>>('/logs/sync');
    return res.data.data;
  },

  async correlateLogs(resourceId: string) {
    const res = await api.get('/logs/correlate', { params: { resourceId } });
    return res.data.data;
  },

  async getReportsOverview() {
    const res = await api.get('/reports');
    return res.data.data;
  },

  async createReportSchedule(payload: {
    name: string;
    reportType: string;
    format: string;
    frequency: string;
    recipientEmail: string;
  }) {
    const res = await api.post('/reports/schedules', payload);
    return res.data.data;
  },

  async downloadReport(format: 'csv' | 'pdf', type: string, provider?: CloudProvider): Promise<Blob> {
    const res = await api.get(`/reports/export/${format}`, {
      params: { type, provider },
      responseType: 'blob',
    });
    return res.data;
  },

  async listAuditLogs(q?: string): Promise<AuditLogItem[]> {
    const res = await api.get<ApiResponse<AuditLogItem[]>>('/audit-logs', { params: { q } });
    return res.data.data;
  },

  async listNotifications(): Promise<NotificationItem[]> {
    const res = await api.get<ApiResponse<NotificationItem[]>>('/notifications');
    return res.data.data;
  },

  async markNotificationRead(id: number): Promise<void> {
    await api.patch(`/notifications/${id}/read`);
  },

  async markAllNotificationsRead(): Promise<void> {
    await api.patch('/notifications/read-all');
  },
};
