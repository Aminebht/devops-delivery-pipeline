data "aws_vpc" "default" {
  default = true
}

data "aws_subnet" "selected" {
  for_each = toset(var.subnet_ids)
  id       = each.value
}

data "aws_iam_role" "cluster" {
  name = var.cluster_role_name
}

data "aws_iam_role" "node" {
  name = var.node_role_name
}

locals {
  subnet_ids                = [for subnet in data.aws_subnet.selected : subnet.id]
  subnet_availability_zones = [for subnet in data.aws_subnet.selected : subnet.availability_zone]
}

resource "aws_eks_cluster" "foyer" {
  name     = var.cluster_name
  role_arn = data.aws_iam_role.cluster.arn
  version  = var.kubernetes_version

  vpc_config {
    subnet_ids              = local.subnet_ids
    endpoint_private_access = true
    endpoint_public_access  = true
    public_access_cidrs     = [var.operator_cidr]
  }

  access_config {
    authentication_mode                         = "API"
    bootstrap_cluster_creator_admin_permissions = true
  }

  lifecycle {
    precondition {
      condition = alltrue([
        for subnet in data.aws_subnet.selected : subnet.vpc_id == data.aws_vpc.default.id
      ])
      error_message = "All subnet_ids must belong to the default VPC."
    }

    precondition {
      condition     = length(distinct(local.subnet_availability_zones)) == length(local.subnet_availability_zones)
      error_message = "Subnet IDs must span distinct Availability Zones."
    }
  }
}

resource "aws_eks_node_group" "foyer" {
  cluster_name    = aws_eks_cluster.foyer.name
  node_group_name = "${var.cluster_name}-nodes"
  node_role_arn   = data.aws_iam_role.node.arn
  subnet_ids      = local.subnet_ids
  capacity_type   = "ON_DEMAND"
  instance_types  = ["t3.medium"]
  ami_type        = "AL2023_x86_64_STANDARD"

  scaling_config {
    desired_size = 1
    min_size     = 1
    max_size     = 1
  }
}

resource "aws_vpc_security_group_ingress_rule" "frontend_nodeport" {
  security_group_id = aws_eks_cluster.foyer.vpc_config[0].cluster_security_group_id
  description       = "Public Foyer demo frontend"
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "tcp"
  from_port         = 30080
  to_port           = 30080
}
