import { useEffect, useState } from 'react';
import { Client } from '@stomp/stompjs';
import type { InfrastructureHealthSummary, MetricPoint } from '../types';

export interface LiveTelemetryState {
  connected: boolean;
  lastUpdated: string | null;
  latestMetrics: MetricPoint[];
  health: InfrastructureHealthSummary | null;
}

export function useLiveTelemetry(enabled = true): LiveTelemetryState {
  const [state, setState] = useState<LiveTelemetryState>({
    connected: false,
    lastUpdated: null,
    latestMetrics: [],
    health: null,
  });

  useEffect(() => {
    if (!enabled) return;

    const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const brokerURL = import.meta.env.VITE_WS_URL || `${protocol}://${window.location.host}/ws/monitoring`;

    const client = new Client({
      brokerURL,
      reconnectDelay: 8000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setState((prev) => ({ ...prev, connected: true }));
        client.subscribe('/topic/metrics', (message) => {
          try {
            const payload = JSON.parse(message.body);
            setState({
              connected: true,
              lastUpdated: payload.timestamp,
              latestMetrics: payload.latestMetrics || [],
              health: payload.health || null,
            });
          } catch {
            // ignore malformed frame
          }
        });
      },
      onDisconnect: () => {
        setState((prev) => ({ ...prev, connected: false }));
      },
      onStompError: () => {
        setState((prev) => ({ ...prev, connected: false }));
      },
      onWebSocketError: () => {
        setState((prev) => ({ ...prev, connected: false }));
      },
    });

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [enabled]);

  return state;
}
