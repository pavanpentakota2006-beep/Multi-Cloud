# CloudPulse AI — REST & WebSocket API Documentation

Interactive Swagger UI is available at `http://localhost:8080/swagger-ui.html` (OpenAPI JSON: `/v3/api-docs`).

All responses conform to:
```json
{
  "success": true,
  "message": "Infrastructure metrics retrieved",
  "data": {},
  "timestamp": "2026-12-12T15:30:00Z",
  "demoMode": true
}
```

## Endpoints

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Register user & workspace |
| POST | `/api/v1/auth/login` | Public | Authenticate & issue JWT |
| GET | `/api/v1/auth/me` | Any Auth | Current user profile |
| GET | `/api/v1/auth/users` | ADMIN | List organization members |
| PATCH | `/api/v1/auth/users/{id}` | ADMIN | Update member role / active state |
| GET | `/api/v1/dashboard/overview` | Any Auth | Aggregated KPIs, charts, alerts & insights |
| GET | `/api/v1/cloud/accounts` | Any Auth | List connected AWS/Azure/GCP accounts |
| POST | `/api/v1/cloud/accounts` | ADMIN, DEVOPS | Validate & connect cloud account |
| POST | `/api/v1/cloud/accounts/{id}/sync` | ADMIN, DEVOPS | Sync single provider safely |
| DELETE | `/api/v1/cloud/accounts/{id}` | ADMIN, DEVOPS | Disconnect account |
| GET | `/api/v1/cloud/providers/health` | Any Auth | Per-provider health & status |
| GET | `/api/v1/cloud/resources` | Any Auth | Filterable multi-cloud inventory |
| GET | `/api/v1/monitoring/metrics` | Any Auth | Latest & historical time-series metrics |
| GET | `/api/v1/monitoring/health` | Any Auth | Overall health summary |
| GET | `/api/v1/monitoring/sla` | Any Auth | 30-day SLA compliance report |
| POST | `/api/v1/monitoring/collect` | Any Auth | Trigger immediate collection & WS broadcast |
| GET | `/api/v1/costs/summary` | Any Auth | Spend breakdown, budgets, idle savings |
| GET | `/api/v1/costs/forecast` | Any Auth | Linear regression spending forecast |
| POST | `/api/v1/costs/budgets` | ADMIN, DEVOPS | Create monthly budget guardrail |
| GET | `/api/v1/alerts` | Any Auth | Deduplicated alerts feed |
| GET | `/api/v1/alerts/rules` | Any Auth | Custom alert rules |
| POST | `/api/v1/alerts/rules` | ADMIN, DEVOPS | Create threshold rule |
| PATCH | `/api/v1/alerts/{id}/acknowledge` | ADMIN, DEVOPS, SECURITY_ANALYST | Acknowledge alert |
| PATCH | `/api/v1/alerts/{id}/resolve` | ADMIN, DEVOPS, SECURITY_ANALYST | Resolve alert |
| GET | `/api/v1/incidents` | Any Auth | List incidents |
| POST | `/api/v1/incidents` | ADMIN, DEVOPS, SECURITY_ANALYST | Declare incident |
| PATCH | `/api/v1/incidents/{id}` | ADMIN, DEVOPS, SECURITY_ANALYST | Update status / priority |
| GET | `/api/v1/security/findings` | Any Auth | Security posture score & findings |
| PATCH | `/api/v1/security/findings/{id}/status` | ADMIN, SECURITY_ANALYST | Update finding status |
| GET | `/api/v1/kubernetes/clusters` | Any Auth | List EKS, AKS, GKE clusters |
| GET | `/api/v1/kubernetes/clusters/{id}/workloads` | Any Auth | Inspect cluster deployments |
| POST | `/api/v1/kubernetes/clusters/sync` | ADMIN, DEVOPS | Sync live AWS EKS clusters |
| POST | `/api/v1/kubernetes/clusters/connect-live` | ADMIN, DEVOPS | Connect live Kubernetes API server |
| GET | `/api/v1/logs` | Any Auth | Search infrastructure logs |
| GET | `/api/v1/logs/correlate` | Any Auth | Correlate logs by resource ID |
| POST | `/api/v1/logs/sync` | ADMIN, DEVOPS, SECURITY_ANALYST | Sync live AWS CloudWatch Logs |
| GET | `/api/v1/ai/insights` | Any Auth | List persisted AI advisory insights |
| POST | `/api/v1/ai/insights` | Any Auth | Run anomaly scan & generate insights |
| GET | `/api/v1/ai/anomalies` | Any Auth | Real-time Z-score & outlier detection |
| POST | `/api/v1/ai/chat` | Any Auth | Ask AI Copilot natural-language questions |
| GET | `/api/v1/reports` | Any Auth | Report types & schedules |
| GET | `/api/v1/reports/export/pdf` | Any Auth | Download PDF report |
| GET | `/api/v1/reports/export/csv` | Any Auth | Download CSV report |
| GET | `/api/v1/audit-logs` | ADMIN, DEVOPS, SECURITY_ANALYST | Immutable audit trail |

## WebSocket Endpoint
- STOMP Broker Endpoint: `ws://localhost:8080/ws/monitoring`
- Subscriptions: `/topic/metrics` (live snapshots every 15s), `/topic/notifications`
