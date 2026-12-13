# Local Setup & Developer Guide

## Prerequisites
- Java 21+ (JDK) & Maven 3.9+
- Node.js 20+ & npm 10+
- Optional: Docker & Docker Compose (for PostgreSQL 16, Redis 7, Kafka, Prometheus, Grafana, OpenTelemetry)

## 1. Quick Standalone Run (Zero External Dependencies)
The `dev` Spring profile boots with H2 (PostgreSQL compatibility mode) and seeds realistic demo telemetry across AWS, Azure, and GCP.

```bash
# Terminal 1: Start Backend
cd backend
mvn spring-boot:run

# Terminal 2: Start Frontend
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` and sign in using the demo RBAC buttons (`admin@cloudpulse.ai` / `CloudPulse#2026`).

## 2. Full Stack via Docker Compose
```bash
cp .env.example .env
docker compose up --build
```
To include Apache Kafka, Grafana, and OpenTelemetry Collector:
```bash
docker compose --profile observability up --build
```
- Frontend: `http://localhost:5173`
- Backend API & Swagger: `http://localhost:8080/swagger-ui.html`
- Prometheus: `http://localhost:9090`
- Grafana (`observability` profile): `http://localhost:3000` (admin / cloudpulse)

## 3. Enabling Live Gemini AI Copilot
Set `GEMINI_API_KEY` in `.env` or environment variables before running the backend. Without `GEMINI_API_KEY`, CloudPulse automatically uses its deterministic statistical advisory fallback.
