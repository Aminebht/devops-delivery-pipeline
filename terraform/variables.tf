variable "aws_region" {
  description = "AWS region for the Foyer EKS cluster."
  type        = string
  default     = "us-east-1"
}

variable "cluster_name" {
  description = "Name of the Foyer EKS cluster."
  type        = string
  default     = "foyer-eks"
}

variable "kubernetes_version" {
  description = "Kubernetes version for the EKS control plane."
  type        = string
}

variable "operator_cidr" {
  description = "Public IPv4 /32 allowed to reach the Kubernetes API endpoint."
  type        = string

  validation {
    condition     = can(cidrnetmask(var.operator_cidr)) && can(regex("/32$", var.operator_cidr))
    error_message = "operator_cidr must be a valid IPv4 CIDR with a /32 mask."
  }
}

variable "subnet_ids" {
  description = "At least two existing public subnet IDs in the default VPC, spanning distinct AZs."
  type        = list(string)

  validation {
    condition     = length(var.subnet_ids) >= 2 && length(distinct(var.subnet_ids)) == length(var.subnet_ids)
    error_message = "Provide at least two distinct subnet IDs."
  }
}

variable "cluster_role_name" {
  description = "Name of the existing IAM role for the EKS control plane."
  type        = string
}

variable "node_role_name" {
  description = "Name of the existing IAM role for the managed node group."
  type        = string
}