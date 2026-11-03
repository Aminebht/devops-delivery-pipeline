# Supervision de Foyer

Les deux services de supervision sont de type ClusterIP. Grafana donne un accès en lecture seule à l'intérieur du cluster pour la démonstration. Ouvrir les interfaces via des redirections de ports locales.

Le déploiement Foyer doit utiliser une image construite avec Actuator et Micrometer. Prometheus interroge le service Foyer du même namespace toutes les dix secondes sur `/tpFoyer17/actuator/prometheus`.

Depuis la racine du dépôt, remplacer `<contexte>` et `<namespace>` par ceux où Foyer est déployé.

```powershell
kubectl --context <contexte> -n <namespace> apply -k k8s/monitoring
kubectl --context <contexte> -n <namespace> port-forward svc/foyer-prometheus 19090:9090
kubectl --context <contexte> -n <namespace> port-forward svc/foyer-grafana 13000:3000
```

Ouvrir [la cible Prometheus](http://127.0.0.1:19090/targets) et [le tableau de bord Foyer](http://127.0.0.1:13000/d/foyer-monitoring). Exécuter quelques requêtes HTTP sur l'API Foyer pour alimenter les graphiques de trafic, d'erreurs et de temps de réponse. Le panneau mémoire présente le tas JVM.

Les données Prometheus sont temporaires. La configuration et le tableau de bord sont chargés depuis les fichiers de ce dossier à chaque déploiement.
