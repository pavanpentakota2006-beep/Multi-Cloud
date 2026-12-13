import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Outlet, Route, Routes } from 'react-router-dom';
import { FilterProvider } from '../context/FilterContext';
import { Dashboard } from '../pages/Dashboard';

vi.mock('../services/monitoringService', () => ({
  monitoringService: {
    getDashboardOverview: vi.fn().mockResolvedValue({
      health: {
        cpuUsage: 48.2,
        memoryUsage: 61.5,
        diskUsage: 49.0,
        availability: 99.95,
        totalResources: 16,
        healthyResources: 13,
        warningResources: 2,
        criticalResources: 1,
        connectedProviders: 3,
        demoMode: true,
        evaluatedAt: new Date().toISOString(),
      },
      providerHealth: [
        { provider: 'AWS', healthScore: 98, totalResources: 6, healthyResources: 5, degradedResources: 1, status: 'HEALTHY', dataSource: 'DEMO_SIMULATED', message: 'Preview' },
        { provider: 'AZURE', healthScore: 95, totalResources: 5, healthyResources: 4, degradedResources: 1, status: 'DEGRADED', dataSource: 'DEMO_SIMULATED', message: 'Preview' },
        { provider: 'GCP', healthScore: 99, totalResources: 5, healthyResources: 5, degradedResources: 0, status: 'HEALTHY', dataSource: 'DEMO_SIMULATED', message: 'Preview' },
      ],
      timeSeries: [],
      monthlySpend: 10240.5,
      spendByProvider: { AWS: 4800, AZURE: 3200, GCP: 2240.5 },
      potentialSavings: 349.76,
      activeAlertsCount: 2,
      recentAlerts: [],
      securityScore: 63,
      openFindingsCount: 5,
      topInsights: [],
      demoMode: true,
    }),
  },
}));

describe('Dashboard Overview Page', () => {
  it('renders multi-cloud KPI cards, provider health cards, and demo banner', async () => {
    render(
      <FilterProvider>
        <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
          <Routes>
            <Route element={<Outlet context={{ connected: false, lastUpdated: null, latestMetrics: [], health: null }} />}>
              <Route path="/" element={<Dashboard />} />
            </Route>
          </Routes>
        </MemoryRouter>
      </FilterProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('Infrastructure Overview')).toBeInTheDocument();
    });
    expect(screen.getByText(/DEMO PREVIEW:/i)).toBeInTheDocument();
    expect(screen.getByText('16')).toBeInTheDocument();
    expect(screen.getByText('Amazon Web Services')).toBeInTheDocument();
    expect(screen.getByText('Microsoft Azure')).toBeInTheDocument();
    expect(screen.getByText('Google Cloud Platform')).toBeInTheDocument();
  });
});
