import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { FilterProvider } from '../context/FilterContext';
import { Alerts } from '../pages/Alerts';

vi.mock('../services/alertService', () => ({
  alertService: {
    listAlerts: vi.fn().mockResolvedValue([
      {
        id: 1,
        ruleId: 10,
        resourceId: 'i-0b44e81d77c2091b4',
        resourceName: 'ml-inference-worker-02',
        provider: 'AWS',
        metric: 'CPU',
        observedValue: 93.8,
        thresholdValue: 85.0,
        message: 'ml-inference-worker-02 (AWS): CPU observed at 93.80 (threshold > 85.00)',
        severity: 'CRITICAL',
        status: 'OPEN',
        occurrenceCount: 4,
        acknowledgedBy: null,
        firstSeenAt: new Date().toISOString(),
        lastSeenAt: new Date().toISOString(),
      },
    ]),
    listRules: vi.fn().mockResolvedValue([
      {
        id: 10,
        name: 'High CPU Saturation',
        provider: null,
        metric: 'CPU',
        operator: '>',
        threshold: 85,
        severity: 'CRITICAL',
        enabled: true,
        notifyEmail: false,
        createdBy: 'admin@cloudpulse.ai',
        createdAt: new Date().toISOString(),
      },
    ]),
    acknowledgeAlert: vi.fn(),
    resolveAlert: vi.fn(),
    createRule: vi.fn(),
    deleteRule: vi.fn(),
  },
}));

describe('Alerts Page', () => {
  it('renders deduplicated alert occurrence counter and configured alert rules', async () => {
    render(
      <FilterProvider>
        <Alerts />
      </FilterProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('Intelligent Alert Center')).toBeInTheDocument();
    });
    expect(screen.getByText('4x occurrences')).toBeInTheDocument();
    expect(screen.getByText('High CPU Saturation')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Acknowledge/i })).toBeInTheDocument();
  });
});
