# CloudPulse AI — Database Schema & ER Diagram

## Entity-Relationship Diagram

```mermaid
erDiagram
    ORGANIZATIONS ||--o{ ORGANIZATION_MEMBERS : has
    USERS ||--o{ ORGANIZATION_MEMBERS : belongs_to
    ORGANIZATIONS ||--o{ CLOUD_ACCOUNTS : owns
    ORGANIZATIONS ||--o{ ALERT_RULES : defines
    ORGANIZATIONS ||--o{ BUDGETS : tracks
    ORGANIZATIONS ||--o{ AI_INSIGHTS : receives
    ORGANIZATIONS ||--o{ SECURITY_FINDINGS : audits
    ORGANIZATIONS ||--o{ INCIDENTS : manages
    CLOUD_ACCOUNTS ||--o{ CLOUD_REGIONS : spans
    CLOUD_ACCOUNTS ||--o{ CLOUD_RESOURCES : discovers
    CLOUD_ACCOUNTS ||--o{ CLOUD_COSTS : incurs
    CLOUD_ACCOUNTS ||--o{ KUBERNETES_CLUSTERS : hosts
    CLOUD_RESOURCES ||--o{ RESOURCE_METRICS : records
    CLOUD_RESOURCES ||--o{ ALERTS : triggers
    ALERT_RULES ||--o{ ALERTS : evaluates
    USERS ||--o{ INCIDENTS : assigned_to
    USERS ||--o{ AUDIT_LOGS : performs
    USERS ||--o{ NOTIFICATIONS : receives
```

## Production Scaling Recommendations
- **Flyway Migrations**: Managed in `backend/src/main/resources/db/migration/V1__*.sql` through `V8__*.sql`.
- **Indexes**: Composite indexes on `(resource_id, recorded_at DESC)`, `(billing_date, provider)`, and `(dedup_key, status)`.
- **Time-Series Partitioning / TimescaleDB**: In high-volume production deployments, convert `resource_metrics` to a TimescaleDB hypertable (`SELECT create_hypertable('resource_metrics', 'recorded_at');`) with 30-day retention policies.
- **Credential Hygiene**: `cloud_accounts.credential_reference` holds masked/vault identifiers while `encrypted_metadata` stores AES-256-GCM encrypted material.
