terraform {
  required_version = ">= 1.6.0"
  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.0"
    }
  }
}

provider "azurerm" {
  features {}
}

variable "location" {
  type    = string
  default = "eastus"
}

variable "subscription_id" {
  type = string
}

variable "service_principal_object_id" {
  type        = string
  description = "Object ID of the Azure AD App Registration used by CloudPulse AI"
}

resource "azurerm_resource_group" "cloudpulse" {
  name     = "rg-cloudpulse-ai"
  location = var.location
}

resource "azurerm_role_assignment" "monitoring_reader" {
  scope                = "/subscriptions/${var.subscription_id}"
  role_definition_name = "Monitoring Reader"
  principal_id         = var.service_principal_object_id
}

resource "azurerm_role_assignment" "reader" {
  scope                = "/subscriptions/${var.subscription_id}"
  role_definition_name = "Reader"
  principal_id         = var.service_principal_object_id
}
