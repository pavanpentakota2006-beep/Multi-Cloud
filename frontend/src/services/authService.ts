import { api } from './api';
import type { ApiResponse, AuthResponse, UserRole, UserSummary } from '../types';

export const authService = {
  async login(email: string, password: string): Promise<AuthResponse> {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/login', { email, password });
    return res.data.data;
  },

  async register(name: string, email: string, password: string, organizationName?: string): Promise<AuthResponse> {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/register', {
      name,
      email,
      password,
      organizationName,
    });
    return res.data.data;
  },

  async me(): Promise<UserSummary> {
    const res = await api.get<ApiResponse<UserSummary>>('/auth/me');
    return res.data.data;
  },

  async listUsers(): Promise<UserSummary[]> {
    const res = await api.get<ApiResponse<UserSummary[]>>('/auth/users');
    return res.data.data;
  },

  async updateUser(id: number, payload: { role?: UserRole; active?: boolean }): Promise<UserSummary> {
    const res = await api.patch<ApiResponse<UserSummary>>(`/auth/users/${id}`, payload);
    return res.data.data;
  },
};
