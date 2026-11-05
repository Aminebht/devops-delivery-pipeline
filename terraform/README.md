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

Pour un environnement neuf, le plan propose le cluster EKS, son groupe de nœuds et une règle réseau pour le frontend. Conserver les variables et le plan hors du dépôt. La création des ressources EKS est une étape distincte après validation du plan et des permissions du lab.

## Déploiement EKS depuis Jenkins

Dans Jenkins, activer `DEPLOY_TO_EKS` et renseigner `DOCKERHUB_REPOSITORY` avec le dépôt Docker Hub de Foyer. La pipeline vérifie le profil AWS, initialise et valide Terraform, prépare le plan, met à jour le kubeconfig EKS et déploie le digest publié par le build. Elle attend que MySQL soit prêt, puis vérifie les réponses HTTP de Swagger et de l’API.

L’agent Windows doit pouvoir lire le profil `default` du lab et les fichiers privés dans `%LOCALAPPDATA%\Foyer-Terraform`. Le dossier `eks-live` contient l’état Terraform déjà utilisé pour ce cluster. L’agent utilise ce même état pour éviter de créer un second cluster. Ne pas exécuter une commande Terraform manuelle sur cet état en même temps qu’un build Jenkins. Le kubeconfig EKS reste dans le dossier privé et le cluster local fournit le secret Docker Hub en lecture seule si ce secret manque dans EKS.

Un plan sans changement réutilise le cluster existant. Sur un cluster existant, Jenkins peut créer uniquement la règle publique IPv4 TCP 30080 dans le groupe de sécurité EKS prévu. `EKS_APPROVE_CREATE` autorise la création du cluster prévu, de son groupe de nœuds et de cette règle si l’état est présent et que le cluster n’existe pas. Les plans qui modifient, remplacent ou suppriment des ressources s’arrêtent avant l’application. Laisser `DEPLOY_TO_EKS` désactivé pour un build sans déploiement.

Après la réouverture du Learner Lab, actualiser les identifiants AWS du profil `default` et vérifier que le nœud EKS est `Ready` avant de lancer le déploiement Jenkins. MySQL utilise le dossier `/var/lib/foyer-eks/mysql` du nœud qui l’héberge. Les données restent disponibles si le pod redémarre sur ce même nœud. Sur un nouveau nœud, MySQL initialise une base de démonstration vide. Les anciens PV et PVC, s’ils existent, restent en place.

## Frontend public avec NodePort

Jenkins construit deux images dans le même dépôt Docker Hub. Les tags du frontend commencent par `frontend-`. Le fichier `target/dockerhub-frontend-image.txt` contient son digest vérifié. Le déploiement `foyer-ui` utilise ce digest et un service NodePort sur TCP 30080.

Le navigateur atteint `http://<IPv4-publique-du-worker>:30080`. Nginx sert Angular et transmet les routes `/tpFoyer17/api/foyers/` au service interne Foyer. Le déploiement vérifie la page et la réponse de l’API par cette URL publique, puis archive l’adresse dans `target/foyer-public-url.txt`. Relire l’adresse après un changement de worker.

Cette démonstration utilise HTTP et les opérations CRUD publiques de l’application, sans authentification. Utiliser uniquement des données de test. La règle Terraform ouvre seulement TCP 30080. MySQL, le backend et la supervision conservent leurs services ClusterIP.
