import { api } from './api';
import type { Alert, AlertRule, ApiResponse, CloudProvider } from '../types';

export const alertService = {
  async listAlerts(params?: {
    provider?: CloudProvider;
    status?: string;
    severity?: string;
  }): Promise<Alert[]> {
    const res = await api.get<ApiResponse<Alert[]>>('/alerts', { params });
    return res.data.data;
  },

  async listRules(): Promise<AlertRule[]> {
    const res = await api.get<ApiResponse<AlertRule[]>>('/alerts/rules');
    return res.data.data;
  },

  async createRule(payload: {
    name: string;
    provider: CloudProvider | null;
    metric: string;
    operator: string;
    threshold: number;
    severity: string;
    notifyEmail: boolean;
  }): Promise<AlertRule> {
    const res = await api.post<ApiResponse<AlertRule>>('/alerts/rules', payload);
    return res.data.data;
  },

  async deleteRule(id: number): Promise<void> {
    await api.delete(`/alerts/rules/${id}`);
  },

  async acknowledgeAlert(id: number): Promise<Alert> {
    const res = await api.patch<ApiResponse<Alert>>(`/alerts/${id}/acknowledge`);
    return res.data.data;
  },

  async resolveAlert(id: number): Promise<Alert> {
    const res = await api.patch<ApiResponse<Alert>>(`/alerts/${id}/resolve`);
    return res.data.data;
  },
};
