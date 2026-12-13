import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '15s', target: 10 },
    { duration: '30s', target: 25 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<400'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.API_URL || 'http://localhost:8080/api/v1';

export function setup() {
  const res = http.post(`${BASE_URL}/auth/login`, JSON.stringify({
    email: __ENV.TEST_EMAIL || 'admin@cloudpulse.ai',
    password: __ENV.TEST_PASSWORD || 'CloudPulse#2026',
  }), { headers: { 'Content-Type': 'application/json' } });

  return { token: res.json('data.token') };
}

export default function (data) {
  const params = {
    headers: { Authorization: `Bearer ${data.token}` },
  };

  const overview = http.get(`${BASE_URL}/dashboard/overview`, params);
  check(overview, { 'overview 200': (r) => r.status === 200 });

  const metrics = http.get(`${BASE_URL}/monitoring/metrics?hours=24`, params);
  check(metrics, { 'metrics 200': (r) => r.status === 200 });

  sleep(1);
}
