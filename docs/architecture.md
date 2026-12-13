# CloudPulse AI — System Architecture

## High-Level Architecture

```mermaid
flowchart TD
    Users["DevOps / SRE / SecOps / FinOps Users"] --> UI["React 18 + TypeScript + Tailwind UI"]
    UI -->|REST HTTPS + STOMP WebSocket| Gateway["Spring Boot 3 Modular Monolith API"]

    subgraph Core["Backend Domain Modules"]
        Auth["Auth & RBAC (JWT)"]
        Cloud["Cloud Orchestration & Encryption"]
        Mon["Monitoring & SLA Engine"]
        FinOps["Cost & Forecast Engine"]
        Alerts["Alert Deduplication & Notifications"]
        Sec["Security Posture & Audit"]
        AI["AI Copilot & Anomaly Detection"]
    end

    Gateway --> Auth & Cloud & Mon & FinOps & Alerts & Sec & AI

    Cloud --> Adapter["CloudAdapter Abstraction"]
    Adapter --> AWS["AwsCloudAdapter (STS, EC2, S3, RDS, CloudWatch, CE)"]
    Adapter --> Azure["AzureCloudAdapter (AAD, Compute, Storage, Monitor)"]
    Adapter --> GCP["GcpCloudAdapter (SA Auth, Compute, Storage, Monitoring)"]

    Mon --> DB[("PostgreSQL 16 / H2 Dev")]
    Mon --> Redis[("Redis 7 Cache")]
    Mon --> Kafka[("Apache Kafka Pipeline")]
    Mon --> OTel["OpenTelemetry & Prometheus / Grafana"]
    AI --> Gemini["Google Gemini API (Grounded Advisory)"]
```

## Key Architectural Decisions

1. **Modular Monolith First**: Clean package boundaries (`auth`, `cloud`, `resources`, `monitoring`, `costs`, `alerts`, `incidents`, `security`, `kubernetes`, `logs`, `ai`, `reports`, `audit`) decoupled via Spring `ApplicationEventPublisher` events.
2. **Unified `CloudAdapter` Abstraction**: Adding a new provider only requires implementing `CloudAdapter` without modifying monitoring, alerting, or FinOps code.
3. **Fault Isolation & Exponential Backoff**: Each cloud account sync runs inside an isolated try/catch boundary with `CloudRetryExecutor` retries so one disconnected provider never interrupts sibling providers.
4. **Honest Telemetry & Advisory AI**: Missing metrics stay `null` (rendered `N/A`), demo accounts are explicitly flagged `DEMO_SIMULATED`, and AI insights strictly cite observed database evidence without performing autonomous mutations.
