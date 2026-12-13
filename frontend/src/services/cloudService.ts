import { api } from './api';
import type {
  ApiResponse,
  CloudAccountSummary,
  CloudHealth,
  CloudProvider,
  CloudResource,
} from '../types';

export interface ConnectAccountPayload {
  provider: CloudProvider;
  accountName: string;
  externalAccountId: string;
  authMode: 'DEMO_SIMULATED' | 'LIVE_API';
  region?: string;
  secretReference?: string;
  awsAccessKeyId?: string;
  awsSecretAccessKey?: string;
  azureTenantId?: string;
  azureClientId?: string;
  azureClientSecret?: string;
  gcpServiceAccountJson?: string;
}

export const cloudService = {
  async listAccounts(): Promise<CloudAccountSummary[]> {
    const res = await api.get<ApiResponse<CloudAccountSummary[]>>('/cloud/accounts');
    return res.data.data;
  },

  async connectAccount(payload: ConnectAccountPayload): Promise<CloudAccountSummary> {
    const res = await api.post<ApiResponse<CloudAccountSummary>>('/cloud/accounts', payload);
    return res.data.data;
  },

  async syncAccount(id: number): Promise<CloudAccountSummary> {
    const res = await api.post<ApiResponse<CloudAccountSummary>>(`/cloud/accounts/${id}/sync`);
    return res.data.data;
  },

  async disconnectAccount(id: number): Promise<void> {
    await api.delete(`/cloud/accounts/${id}`);
  },

  async getProvidersHealth(): Promise<CloudHealth[]> {
    const res = await api.get<ApiResponse<CloudHealth[]>>('/cloud/providers/health');
    return res.data.data;
  },

  async listResources(params?: {
    provider?: CloudProvider;
    category?: string;
    status?: string;
    q?: string;
  }): Promise<CloudResource[]> {
    const res = await api.get<ApiResponse<CloudResource[]>>('/cloud/resources', { params });
    return res.data.data;
  },
};
