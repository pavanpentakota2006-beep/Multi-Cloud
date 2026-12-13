import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { Server } from 'lucide-react';
import { MetricCard } from '../components/dashboard/MetricCard';
import { formatMetric } from '../utils/format';

describe('MetricCard & null metric handling', () => {
  it('renders N/A when metric value is null or undefined instead of displaying 0', () => {
    render(<MetricCard title="Bucket CPU" value={null} icon={Server} />);
    expect(screen.getByText('N/A')).toBeInTheDocument();
    expect(screen.queryByText('0%')).not.toBeInTheDocument();
    expect(formatMetric(null)).toBe('N/A');
    expect(formatMetric(undefined)).toBe('N/A');
    expect(formatMetric(42.56)).toBe('42.6%');
  });

  it('renders numeric metrics accurately', () => {
    render(<MetricCard title="Total Resources" value={16} subtitle="3 clouds" icon={Server} />);
    expect(screen.getByText('16')).toBeInTheDocument();
    expect(screen.getByText('3 clouds')).toBeInTheDocument();
  });
});
