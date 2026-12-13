terraform {
  required_version = ">= 1.6.0"
  required_providers {
    google = {
      source  = "hashicorp/google"
      version = "~> 6.0"
    }
  }
}

provider "google" {
  project = var.gcp_project_id
  region  = var.gcp_region
}

variable "gcp_project_id" {
  type = string
}

variable "gcp_region" {
  type    = string
  default = "us-central1"
}

resource "google_service_account" "cloudpulse_reader" {
  account_id   = "cloudpulse-ai-reader"
  display_name = "CloudPulse AI Read-Only Observability"
}

resource "google_project_iam_member" "monitoring_viewer" {
  project = var.gcp_project_id
  role    = "roles/monitoring.viewer"
  member  = "serviceAccount:${google_service_account.cloudpulse_reader.email}"
}

resource "google_project_iam_member" "compute_viewer" {
  project = var.gcp_project_id
  role    = "roles/compute.viewer"
  member  = "serviceAccount:${google_service_account.cloudpulse_reader.email}"
}

resource "google_project_iam_member" "storage_viewer" {
  project = var.gcp_project_id
  role    = "roles/storage.objectViewer"
  member  = "serviceAccount:${google_service_account.cloudpulse_reader.email}"
}

output "service_account_email" {
  value = google_service_account.cloudpulse_reader.email
}
