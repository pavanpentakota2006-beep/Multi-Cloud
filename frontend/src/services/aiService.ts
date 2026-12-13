import { api } from './api';
import type {
  AiChatResponse,
  AiInsight,
  AnomalyFinding,
  ApiResponse,
  CloudProvider,
} from '../types';

export const aiService = {
  async listInsights(provider?: CloudProvider): Promise<AiInsight[]> {
    const res = await api.get<ApiResponse<AiInsight[]>>('/ai/insights', { params: { provider } });
    return res.data.data;
  },

  async generateInsights(): Promise<AiInsight[]> {
    const res = await api.post<ApiResponse<AiInsight[]>>('/ai/insights');
    return res.data.data;
  },

  async detectAnomalies(provider?: CloudProvider): Promise<AnomalyFinding[]> {
    const res = await api.get<ApiResponse<AnomalyFinding[]>>('/ai/anomalies', { params: { provider } });
    return res.data.data;
  },

  async chat(question: string, providerFilter?: CloudProvider): Promise<AiChatResponse> {
    const res = await api.post<ApiResponse<AiChatResponse>>('/ai/chat', {
      question,
      providerFilter: providerFilter || null,
    });
    return res.data.data;
  },
};
