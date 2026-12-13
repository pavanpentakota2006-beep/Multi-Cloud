# Production Deployment Guide

## Recommended Production Topology
- **Frontend**: Vercel (static Vite build with `VITE_API_BASE_URL` and `VITE_WS_URL` pointing to backend domain)
- **Backend**: AWS ECS Fargate or Render container service (`infrastructure/docker/backend.Dockerfile`, `SPRING_PROFILES_ACTIVE=prod`)
- **Database & Cache**: Managed PostgreSQL 16 + Managed Redis 7
- **Telemetry**: Prometheus scraping `/actuator/prometheus` + OpenTelemetry Collector exporting to Grafana

## Kubernetes Deployment
```bash
# Update secrets in infrastructure/kubernetes/configmaps/cloudpulse-config.yaml first!
kubectl apply -f infrastructure/kubernetes/configmaps/
kubectl apply -f infrastructure/kubernetes/deployments/
kubectl apply -f infrastructure/kubernetes/services/
kubectl apply -f infrastructure/kubernetes/ingress/
```

## Cloud IAM Provisioning (Terraform)
Use least-privilege read-only IAM policies in `infrastructure/terraform/`:
- AWS: `cd infrastructure/terraform/aws && terraform init && terraform plan`
- Azure: `cd infrastructure/terraform/azure && terraform init && terraform plan`
- GCP: `cd infrastructure/terraform/gcp && terraform init && terraform plan`
