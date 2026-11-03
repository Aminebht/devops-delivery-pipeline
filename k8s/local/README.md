# Déploiement Kubernetes local de Foyer

Utiliser un cluster Kubernetes local avec une classe de stockage par défaut. Les commandes ci-dessous ciblent le contexte `kind-foyer-local`.

```powershell
$env:KUBECONFIG = Join-Path $env:LOCALAPPDATA 'Foyer-Kubernetes\kubeconfig'
kubectl --context kind-foyer-local create namespace foyer-local
```

Créer ces deux Secrets dans le namespace `foyer-local`.

- `foyer-mysql` avec les clés `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` et `MYSQL_ROOT_PASSWORD`. Utiliser des identifiants dédiés à cette base de démonstration.
- `foyer-dockerhub-pull` de type `kubernetes.io/dockerconfigjson` avec un jeton Docker Hub en lecture seule.

Appliquer les manifests après la création des Secrets.

```powershell
kubectl --context kind-foyer-local -n foyer-local apply -f k8s/local/mysql.yaml
kubectl --context kind-foyer-local -n foyer-local rollout status deployment/mysql --timeout=6m
kubectl --context kind-foyer-local -n foyer-local apply -f k8s/local/foyer.yaml
kubectl --context kind-foyer-local -n foyer-local rollout status deployment/foyer --timeout=6m
kubectl --context kind-foyer-local -n foyer-local port-forward service/foyer 18084:8082
```

Dans le navigateur, ouvrir [Swagger](http://127.0.0.1:18084/tpFoyer17/swagger-ui/index.html) et [la liste des foyers](http://127.0.0.1:18084/tpFoyer17/api/foyers/getAll). Les deux URL doivent répondre HTTP 200.

MySQL utilise un volume dédié au cluster local. Foyer initialise son schéma dans cette base. L’image Foyer est référencée par le digest vérifié lors du build Jenkins nº 10.
