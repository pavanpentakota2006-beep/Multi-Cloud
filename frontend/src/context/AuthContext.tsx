import React, { createContext, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';
import type { UserSummary } from '../types';

interface AuthContextValue {
  user: UserSummary | null;
  token: string | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (name: string, email: string, password: string, orgName?: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('cloudpulse_token'));
  const [user, setUser] = useState<UserSummary | null>(() => {
    const raw = localStorage.getItem('cloudpulse_user');
    return raw ? (JSON.parse(raw) as UserSummary) : null;
  });
  const [loading, setLoading] = useState<boolean>(!!localStorage.getItem('cloudpulse_token'));

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    authService
      .me()
      .then((u) => {
        setUser(u);
        localStorage.setItem('cloudpulse_user', JSON.stringify(u));
      })
      .catch(() => {
        localStorage.removeItem('cloudpulse_token');
        localStorage.removeItem('cloudpulse_user');
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, [token]);

  const login = async (email: string, password: string) => {
    const auth = await authService.login(email, password);
    localStorage.setItem('cloudpulse_token', auth.token);
    localStorage.setItem('cloudpulse_user', JSON.stringify(auth.user));
    setToken(auth.token);
    setUser(auth.user);
  };

  const register = async (name: string, email: string, password: string, orgName?: string) => {
    const auth = await authService.register(name, email, password, orgName);
    localStorage.setItem('cloudpulse_token', auth.token);
    localStorage.setItem('cloudpulse_user', JSON.stringify(auth.user));
    setToken(auth.token);
    setUser(auth.user);
  };

  const logout = () => {
    localStorage.removeItem('cloudpulse_token');
    localStorage.removeItem('cloudpulse_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
