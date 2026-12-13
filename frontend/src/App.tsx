import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { FilterProvider } from './context/FilterContext';
import { ErrorBoundary } from './components/common/ErrorBoundary';
import { DashboardLayout } from './layouts/DashboardLayout';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { Dashboard } from './pages/Dashboard';
import { CloudProviders } from './pages/CloudProviders';
import { Resources } from './pages/Resources';
import { Monitoring } from './pages/Monitoring';
import { CostAnalysis } from './pages/CostAnalysis';
import { Alerts } from './pages/Alerts';
import { Incidents } from './pages/Incidents';
import { Security } from './pages/Security';
import { Kubernetes } from './pages/Kubernetes';
import { LogAnalytics } from './pages/LogAnalytics';
import { AIInsights } from './pages/AIInsights';
import { Reports } from './pages/Reports';
import { Settings } from './pages/Settings';

const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { token, loading } = useAuth();
  if (loading) {
    return (
      <div className="min-h-screen bg-canvas flex items-center justify-center text-xs text-muted">
        Initializing CloudPulse AI session...
      </div>
    );
  }
  return token ? <>{children}</> : <Navigate to="/login" replace />;
};

export const App: React.FC = () => {
  return (
    <ErrorBoundary>
      <ThemeProvider>
        <AuthProvider>
          <FilterProvider>
            <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
              <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />
                <Route
                  path="/"
                  element={
                    <ProtectedRoute>
                      <DashboardLayout />
                    </ProtectedRoute>
                  }
                >
                  <Route index element={<Dashboard />} />
                  <Route path="monitoring" element={<Monitoring />} />
                  <Route path="resources" element={<Resources />} />
                  <Route path="providers" element={<CloudProviders />} />
                  <Route path="costs" element={<CostAnalysis />} />
                  <Route path="alerts" element={<Alerts />} />
                  <Route path="incidents" element={<Incidents />} />
                  <Route path="security" element={<Security />} />
                  <Route path="kubernetes" element={<Kubernetes />} />
                  <Route path="logs" element={<LogAnalytics />} />
                  <Route path="ai-insights" element={<AIInsights />} />
                  <Route path="reports" element={<Reports />} />
                  <Route path="settings" element={<Settings />} />
                </Route>
                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </BrowserRouter>
          </FilterProvider>
        </AuthProvider>
      </ThemeProvider>
    </ErrorBoundary>
  );
};

export default App;
