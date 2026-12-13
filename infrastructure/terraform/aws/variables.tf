variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "project_name" {
  type    = string
  default = "cloudpulse-ai"
}

variable "trusted_account_arn" {
  type        = string
  description = "IAM Principal ARN permitted to assume the read-only CloudPulse monitoring role"
}

output "readonly_role_arn" {
  value = aws_iam_role.cloudpulse_monitor_role.arn
}

output "ecs_cluster_arn" {
  value = aws_ecs_cluster.cloudpulse.arn
}
