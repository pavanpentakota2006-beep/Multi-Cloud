import { api } from './api';
import type {
  ApiResponse,
  CloudProvider,
  DashboardOverview,
  InfrastructureHealthSummary,
  MetricPoint,
  SlaReportItem,
  TimeSeriesBucket,
} from '../types';

export const monitoringService = {
  async getDashboardOverview(provider?: CloudProvider, hours = 24): Promise<DashboardOverview> {
    const res = await api.get<ApiResponse<DashboardOverview>>('/dashboard/overview', {
      params: { provider, hours },
    });
    return res.data.data;
  },

  async getMetrics(params?: {
    provider?: CloudProvider;
    resourceId?: string;
    hours?: number;
  }): Promise<{ latest: MetricPoint[]; history: TimeSeriesBucket[] }> {
    const res = await api.get<ApiResponse<{ latest: MetricPoint[]; history: TimeSeriesBucket[] }>>(
      '/monitoring/metrics',
      { params }
    );
    return res.data.data;
  },

  async getHealth(provider?: CloudProvider): Promise<InfrastructureHealthSummary> {
    const res = await api.get<ApiResponse<InfrastructureHealthSummary>>('/monitoring/health', {
      params: { provider },
    });
    return res.data.data;
  },

  async getSla(provider?: CloudProvider): Promise<SlaReportItem[]> {
    const res = await api.get<ApiResponse<SlaReportItem[]>>('/monitoring/sla', {
      params: { provider },
    });
    return res.data.data;
  },

  async collectNow(): Promise<MetricPoint[]> {
    const res = await api.post<ApiResponse<MetricPoint[]>>('/monitoring/collect');
    return res.data.data;
  },
};
