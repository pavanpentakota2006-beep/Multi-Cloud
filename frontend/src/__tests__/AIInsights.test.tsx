import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { FilterProvider } from '../context/FilterContext';
import { AIInsights } from '../pages/AIInsights';

vi.mock('../services/aiService', () => ({
  aiService: {
    listInsights: vi.fn().mockResolvedValue([
      {
        id: 1,
        provider: 'AWS',
        resourceId: 'i-0b44e81d77c2091b4',
        category: 'PERFORMANCE_ANOMALY',
        title: 'High CPU saturation on ml-inference-worker-02',
        observation: 'Observed CPU at 93.8% vs 35–50% baseline.',
        recommendation: 'Evaluate horizontal autoscaling.',
        evidence: 'z-score=4.12',
        confidence: 0.94,
        priority: 'HIGH',
        advisoryOnly: true,
        createdAt: new Date().toISOString(),
      },
    ]),
    detectAnomalies: vi.fn().mockResolvedValue([
      {
        resourceId: 'i-0b44e81d77c2091b4',
        resourceName: 'ml-inference-worker-02',
        provider: 'AWS',
        metric: 'CPU',
        observedValue: 93.8,
        baselineRange: '35.0–50.0%',
        zScore: 4.12,
        isolationScore: 0.92,
        severity: 'HIGH',
        summary: 'Observed CPU at 93.8% vs baseline 35.0–50.0%',
        recommendations: ['Inspect active processes'],
        detectedAt: new Date().toISOString(),
      },
    ]),
    generateInsights: vi.fn(),
    chat: vi.fn(),
  },
}));

describe('AIInsights & Copilot Page', () => {
  it('renders advisory safeguard banner, statistical anomaly score, and copilot prompts', async () => {
    render(
      <FilterProvider>
        <AIInsights />
      </FilterProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('AI Infrastructure Copilot')).toBeInTheDocument();
    });
    expect(screen.getByText(/Advisory Safeguard:/i)).toBeInTheDocument();
    expect(screen.getByText(/Z=4.12 \| Score=0.92/i)).toBeInTheDocument();
    expect(screen.getByText(/Why is my AWS CPU utilization increasing\?/i)).toBeInTheDocument();
  });
});
