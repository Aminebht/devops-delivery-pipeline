output "cluster_name" {
  description = "EKS cluster name for kubeconfig setup."
  value       = aws_eks_cluster.foyer.name
}

output "aws_region" {
  description = "AWS region for kubeconfig setup."
  value       = var.aws_region
}