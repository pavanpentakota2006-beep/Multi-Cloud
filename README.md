# CloudPulse AI — Multi-Cloud Infrastructure Intelligence Platform

Enterprise-grade, AI-powered Multi-Cloud Infrastructure Monitoring, FinOps Cost Optimization, Security Posture, and Incident Intelligence Platform spanning **AWS**, **Microsoft Azure**, and **Google Cloud Platform (GCP)** from a unified control plane.

---

## Problem Statement
Modern engineering teams operate distributed workloads across AWS, Azure, and GCP, leading to fragmented telemetry dashboards, undetected cost waste, alert fatigue, and slow root-cause triage. CloudPulse AI consolidates multi-cloud observability, cost forecasting, security auditing, Kubernetes cluster health, and Gemini-powered advisory diagnostics into one cohesive platform.

---

## Key Capabilities (15 Enterprise Modules)
1. **Unified Multi-Cloud Dashboard**: Centralized KPIs, live provider health comparison (AWS, Azure, GCP), and resource telemetry.
2. **Real-Time Infrastructure Monitoring**: WebSocket (`STOMP /ws/monitoring`) streaming, historical CPU/RAM/Disk/Network/Latency charts, and missing-metric integrity (`N/A` rather than zero).
3. **AI-Powered Anomaly Detection**: Rolling Z-score statistical baselines + normalized isolation outlier scoring over observed telemetry.
4. **Cloud Cost Intelligence & Forecasting**: 30-day multi-cloud spend breakdowns, budget guardrails, linear-regression spend forecasts, and idle resource savings discovery.
5. **Intelligent Alert Management**: Custom threshold rules (`>`, `>=`, `<`, `<=`), automatic alert deduplication counters, acknowledge/resolve lifecycle, and optional SMTP notifications.
6. **Cloud Security Monitoring**: Security posture scoring, public storage exposure checks, IAM wildcard privilege checks, network exposure rules, and immutable audit logs.
7. **Kubernetes Monitoring**: Multi-cluster EKS, AKS, and GKE health, node/pod readiness, and deployment workloads.
8. **AI Infrastructure Copilot**: Natural-language Q&A via Google Gemini API (with deterministic statistical fallback) strictly grounded in live database telemetry and advisory-only safeguards.
9. **Predictive Analytics**: Capacity and cost trend slopes with confidence intervals.
10. **SLA Monitoring**: 30-day availability compliance and downtime budget tracking.
11. **Log Analytics**: Searchable multi-cloud log stream with severity/provider filters and OpenTelemetry trace correlation.
12. **Resource Inventory**: Categorized multi-cloud discovery across Compute, Storage, Database, and Kubernetes.
13. **Incident Management**: P1–P4 incident workflow (`OPEN -> INVESTIGATING -> MITIGATED -> RESOLVED`) with AI triage notes.
14. **Multi-User RBAC Access Control**: Stateless JWT authentication with `ADMIN`, `DEVOPS`, `SECURITY_ANALYST`, and `VIEWER` roles.
15. **PDF & CSV Report Generation**: Real downloadable OpenPDF briefings, CSV exports, and recurring schedule configurations.

---

## Technology Stack
| Layer | Stack |
|---|---|
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, Recharts, Lucide Icons, STOMP WebSockets |
| **Backend** | Java 21, Spring Boot 3.4, Spring Security (JWT + RBAC), Spring Data JPA, Flyway |
| **Data & Streaming** | PostgreSQL 16 (H2 PostgreSQL-mode for standalone dev), Redis 7, Apache Kafka |
| **Observability** | Micrometer Prometheus (`/actuator/prometheus`), Grafana dashboards, OpenTelemetry |
| **Cloud SDKs** | AWS SDK v2 (`sts`, `ec2`, `s3`, `rds`, `eks`, `cloudwatch`, `cloudwatchlogs`, `costexplorer`), Azure SDK (`identity`, `compute`, `storage`, `monitor-query`, Cost Management), Google Cloud SDK (`auth`, `compute`, `storage`, `monitoring`) |
| **AI** | Google Gemini API + Statistical Baseline & Outlier Engine |
| **DevOps & IaC** | Docker, Docker Compose, Kubernetes, Terraform (AWS/Azure/GCP), GitHub Actions, k6, OWASP ZAP |

---

## System Architecture

![CloudPulse AI Architecture](docs/screenshots/architecture-overview.svg)

See [docs/architecture.md](docs/architecture.md) and [docs/database-schema.md](docs/database-schema.md) for Mermaid architecture and ER diagrams.

```text
React + TypeScript UI  ──(REST + STOMP WS)──▶  Spring Boot 3 Modular Monolith
                                                     │
                   ┌─────────────────────────────────┼─────────────────────────────────┐
                   ▼                                 ▼                                 ▼
           AwsCloudAdapter                   AzureCloudAdapter                 GcpCloudAdapter
                   │                                 │                                 │
                   └───────────────────────▶  Telemetry Pipeline  ◀────────────────────┘
                                                     │
                       ┌─────────────────────────────┼─────────────────────────────┐
                       ▼                             ▼                             ▼
             PostgreSQL / Flyway             Redis / Kafka                 Prometheus / OTel
```

---

## Quick Start

### Option A: Standalone Local Run (No Docker Required)
1. **Start Backend** (`dev` profile uses embedded H2 PostgreSQL-mode & seeds illustrative demo telemetry):
   ```bash
   cd backend
   mvn spring-boot:run
   ```
2. **Start Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
3. Open `http://localhost:5173` and use the quick RBAC demo buttons (or `admin@cloudpulse.ai` / `CloudPulse#2026`).

### Option B: Full Stack via Docker Compose
```bash
cp .env.example .env
docker compose up --build
```
Run with Kafka, Grafana, and OpenTelemetry Collector:
```bash
docker compose --profile observability up --build
```

---

## Live Cloud vs. Demo Mode
- **Demo Mode (`CLOUDPULSE_DEMO_MODE=true`)**: Clearly labeled with `DEMO PREVIEW` banners and `DEMO_SIMULATED` badges.
- **Live Cloud Mode (`LIVE_API`)**: Connect AWS IAM keys, Azure Service Principal credentials, or GCP Service Account JSON in **Cloud Providers**. Credentials are validated safely against provider auth APIs, encrypted via **AES-256-GCM**, and never returned in plaintext. Disconnected or failing providers are isolated so sibling clouds keep reporting normally.

---

## Testing & Verification
- **Backend Unit & Integration Tests (JUnit 5, Mockito, MockMvc)**:
  ```bash
  cd backend
  mvn test
  ```
- **Frontend Component Tests (Vitest, React Testing Library)**:
  ```bash
  cd frontend
  npm test
  ```
- **Load & Security Testing**: See [tests/performance/k6-load-test.js](tests/performance/k6-load-test.js) and [tests/security/zap-baseline.yml](tests/security/zap-baseline.yml).

---

## Documentation
- [System Architecture](docs/architecture.md)
- [Database Schema & ER Diagram](docs/database-schema.md)
- [API Documentation](docs/api-documentation.md) & [Postman Collection](docs/postman_collection.json)
- [Local Setup Guide](docs/setup-guide.md)
- [Production Deployment Guide](docs/deployment-guide.md)

## Future Enhancements
- Multi-region active-active Kafka telemetry ingestion workers
- Automated Terraform drift detection scanner
- Custom Grafana plugin & Slack/PagerDuty webhook integrations
