# Plan Terraform pour Foyer sur Amazon EKS

Le plan cible un cluster EKS et un groupe avec un nœud `t3.medium`. Il réutilise le VPC par défaut, deux sous-réseaux publics dans des zones différentes et les deux rôles IAM fournis par le lab. L’API Kubernetes est accessible en privé dans le VPC. Son point d’accès public est limité à l’adresse IPv4 de l’opérateur.

Préparer un fichier `terraform.tfvars.json` hors du dépôt avec `aws_region`, `kubernetes_version`, `cluster_role_name`, `node_role_name`, `subnet_ids` et `operator_cidr`. Les sous-réseaux doivent avoir une route active vers une Internet Gateway, attribuer une IPv4 publique aux nœuds et disposer d’adresses libres. Renseigner un CIDR IPv4 `/32` pour l’opérateur. Utiliser le profil AWS temporaire du lab pour l’authentification.

Depuis la racine du dépôt, exécuter les commandes suivantes.

```powershell
$env:AWS_PROFILE = 'default'
$planDir = Join-Path $env:LOCALAPPDATA 'Foyer-Terraform'
$env:TF_DATA_DIR = Join-Path $planDir 'providers'
$inputs = Join-Path $planDir 'terraform.tfvars.json'
$plan = Join-Path $planDir 'foyer-eks.tfplan'
aws sts get-caller-identity --profile $env:AWS_PROFILE
terraform -chdir=terraform init
terraform -chdir=terraform validate
terraform -chdir=terraform plan "-var-file=$inputs" "-out=$plan"
```

Le plan attendu propose deux créations. Conserver les variables et le plan hors du dépôt. La création des ressources EKS est une étape distincte après validation du plan et des permissions du lab.
