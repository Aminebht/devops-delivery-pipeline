# Projet DevOps Foyer

Projet du groupe 10, composé de 4 étudiants. Ce dépôt contient la base Spring fournie pour la gestion des foyers universitaires.

## Base technique

- Java 17 et Spring Boot 3.1.3.
- Maven Wrapper 3.9.4.
- Spring Web, Spring Data JPA et MySQL.
- API REST pour Foyer, Bloc, Chambre, Étudiant, Réservation et Université.
- Documentation Swagger/OpenAPI.

Les sources applicatives proviennent de l’archive `tpFoyer.zip` partagée par l’enseignante. L’import initial conserve leur comportement. La base fournie contenait un test de chargement du contexte Spring. Le dépôt comprend maintenant les tests CRUD Foyer avec et sans Mockito, décrits ci-dessous.

## Démarrage local sous Windows

Prérequis : JDK 17 et un serveur MySQL accessible. Vérifier les outils depuis la racine du dépôt :

```powershell
java -version
.\mvnw.cmd -version
```

La configuration fournie utilise MySQL sur `localhost:3306`, la base `tpFoyer17`, l’utilisateur `root` et un mot de passe vide. Adapter les paramètres à son propre environnement avec les variables Spring, sans enregistrer de mot de passe dans le dépôt :

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/tpFoyer17?createDatabaseIfNotExist=true&serverTimezone=UTC'
$env:SPRING_DATASOURCE_USERNAME = 'votre_utilisateur_mysql'
```

Définir également `SPRING_DATASOURCE_PASSWORD` dans son environnement local si nécessaire, puis démarrer l’application :

```powershell
.\mvnw.cmd spring-boot:run
```

Le port configuré est `8082`, avec le contexte `/tpFoyer17`. Les réglages d’origine se trouvent dans `src/main/resources/application.properties`. Cette commande utilise la base configurée ; réserver une base distincte aux futurs tests d’intégration.

## Travail en équipe avec Git Flow

Le dépôt suit les conventions de l’exemple du cours :

- `main` : versions stables destinées à la production.
- `development` : intégration du travail et préparation de la prochaine version.
- `feature/` : développement des fonctionnalités, à partir de `development`.
- `bugfix/`, `release/`, `hotfix/` et `support/` : autres préfixes configurés par Git Flow, comme dans le cours.
- Tags de version sans préfixe, par exemple `0.1.0`.

Les branches de fonctionnalité et de release sont créées lorsque le travail correspondant commence. Chaque membre utilise son propre nom et son propre email Git pour ses commits.

### Initialisation après un clonage

L’extension Git Flow doit être installée. Sa configuration est locale à chaque clone ; elle ne fait pas partie des fichiers versionnés. Après publication du dépôt, un membre initialise son clone avec :

```powershell
git flow version
git flow init
```

Choisir `main` pour les versions de production et **`development`** pour le développement. Conserver les préfixes `feature/`, `bugfix/`, `release/`, `hotfix/` et `support/`, avec un préfixe de tag vide. Ces conventions correspondent à la première page du support de cours.

### Cycle local pour une fonctionnalité

Depuis un arbre de travail propre, démarrer la tâche avec Git Flow :

```powershell
git switch development
git flow feature start tests-etudiant
```

Effectuer les modifications, les vérifier et les committer sur `feature/tests-etudiant`. Une fois le travail terminé :

```powershell
git flow feature finish tests-etudiant
```

Cette commande intègre la fonctionnalité dans `development`, revient sur cette branche et supprime la branche de fonctionnalité locale. Les commandes `start` et `finish` ne publient pas à elles seules le travail sur GitHub.

### Collaboration avec une pull request

Le cours présente aussi un workflow de revue par pull request. Pour une fonctionnalité intégrée par cette voie, publier sa branche après validation du travail et configuration du remote `origin` :

```powershell
git push -u origin feature/tests-etudiant
```

Créer ensuite une pull request de `feature/tests-etudiant` vers **`development`**, demander une revue puis fusionner après validation. Actualiser le clone local :

```powershell
git switch development
git pull --ff-only
```

Pour cette voie d’intégration, la fusion de la pull request remplace la fusion locale effectuée par `git flow feature finish`. Ne pas intégrer deux fois la même fonctionnalité. La base `development` respecte l’organisation Git Flow ; les diapositives consacrées aux pull requests utilisent un autre dépôt d’illustration.

### Préparation et clôture d’une release

Quand `development` est prêt pour une version, démarrer une release, par exemple :

```powershell
git flow release start 0.1.0
```

Préparer et committer les ajustements de version et les corrections nécessaires sur `release/0.1.0`, puis terminer la release :

```powershell
git flow release finish 0.1.0
```

La clôture fusionne la release dans `main` et `development`, crée le tag `0.1.0` et supprime la branche locale de release. Renseigner les messages de fusion et de tag demandés par Git. Vérifier les résultats :

```powershell
git log --graph --oneline --decorate --all
git tag --list
```

Après validation et autorisation de publication, envoyer les branches et le tag :

```powershell
git push origin main development
git push origin 0.1.0
```

Cette séquence est un mode opératoire pour les futures versions ; elle ne signifie pas qu’une release `0.1.0` existe déjà.

## Tests Foyer et couverture

Le module Foyer comporte huit tests CRUD JUnit 5 : quatre avec Mockito dans `FoyerServiceMockitoTest` et quatre avec Spring et MySQL dans `FoyerServiceTest`. Chaque classe teste l’ajout, la lecture, la modification et la suppression. Le test `contextLoads` reste présent. Les tests de régression des DTO et des entités absentes complètent les huit tests CRUD individuels, qui restent distincts. Consulter les rapports Surefire pour le nombre total courant.

### Tests avec Mockito

Ces tests simulent les repositories et ne nécessitent aucune connexion MySQL ni aucun mot de passe :

```powershell
.\mvnw.cmd -B -Dtest=FoyerServiceMockitoTest test
```

### Tests sans Mockito

Le profil de test utilise uniquement la base **`tpFoyer17_test`** et le compte **`foyer_test`**. Sur le serveur MySQL existant, un administrateur prépare une fois cette base et ce compte, avec un mot de passe propre aux tests :

```sql
CREATE DATABASE IF NOT EXISTS tpFoyer17_test;
CREATE USER IF NOT EXISTS 'foyer_test'@'%' IDENTIFIED BY '<mot_de_passe_test>';
GRANT ALL PRIVILEGES ON tpFoyer17_test.* TO 'foyer_test'@'%';
```

Si le compte existe déjà, utiliser son mot de passe actuel. Ne lui attribuer aucun droit sur la base applicative. Le serveur MySQL doit être démarré avant les tests, y compris dans l’environnement Jenkins.

Créer à la racine du dépôt un fichier local **`.env.test.local`**, ignoré par Git :

```dotenv
FOYER_TEST_DB_PASSWORD=<mot_de_passe_test>
FOYER_TEST_DB_HOST=127.0.0.1
FOYER_TEST_DB_PORT=3306
```

Maven ne lit pas ce fichier automatiquement. Depuis la racine du dépôt, charger les variables dans le processus PowerShell, choisir un JDK 17 installé et lancer la vérification :

```powershell
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot'
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH
$testSettings = ConvertFrom-StringData (Get-Content .env.test.local -Raw)
$env:FOYER_TEST_DB_PASSWORD = $testSettings.FOYER_TEST_DB_PASSWORD
$env:FOYER_TEST_DB_HOST = $testSettings.FOYER_TEST_DB_HOST
$env:FOYER_TEST_DB_PORT = $testSettings.FOYER_TEST_DB_PORT
.\mvnw.cmd -B clean verify
```

Adapter le chemin du JDK à son installation. Dans Jenkins, fournir les mêmes variables avec les credentials Jenkins, sans versionner ni afficher le mot de passe.

Les tests Spring imposent la connexion de test même si le terminal contient encore les variables datasource de l’application. Le profil de test recrée puis supprime ses tables (`create-drop`) ; ne placer aucune donnée à conserver dans `tpFoyer17_test`. Les quatre tests CRUD sont indépendants et transactionnels ; leurs données sont annulées après chaque méthode. Les vérifications de persistance utilisent `flush` puis `clear` pour relire les données depuis MySQL.

### Rapport JaCoCo

La commande `clean verify` lance tous les tests et génère les rapports :

- `target/site/jacoco/index.html` : rapport HTML à ouvrir localement.
- `target/site/jacoco/jacoco.xml` : rapport XML utilisable par SonarQube.
- `target/surefire-reports/` : résultats détaillés des tests.

Aucun seuil de couverture ne bloque la construction. Le rapport porte sur toute l’application ; les huit tests CRUD individuels concernent uniquement Foyer ; les tests de régression supplémentaires couvrent les corrections Sonar. La couverture des autres modules reste à construire avec les autres membres du groupe. Les fichiers sous `target/` et les credentials locaux ne sont pas versionnés.

## Publication Maven vers Nexus

Préparer deux dépôts hébergés Maven2 : `foyer-snapshots` (politique SNAPSHOT, redéploiement autorisé) et `foyer-releases` (politique RELEASE, redéploiement désactivé). Avec Nexus Community Edition, terminer la configuration initiale et accepter sa licence avant les transferts.

Après avoir choisi Java 17 et chargé les variables de test comme ci-dessus, créer à la racine le fichier local ignoré `.env.nexus.local` :

```dotenv
NEXUS_URL=http://127.0.0.1:8081
NEXUS_USERNAME=<utilisateur_de_deploiement>
NEXUS_PASSWORD=<mot_de_passe_de_deploiement>
```

Charger ces valeurs dans PowerShell puis publier :

```powershell
$nexusSettings = ConvertFrom-StringData (Get-Content .env.nexus.local -Raw)
$env:NEXUS_USERNAME = $nexusSettings.NEXUS_USERNAME
$env:NEXUS_PASSWORD = $nexusSettings.NEXUS_PASSWORD
.\mvnw.cmd -B -s config/maven-settings.xml clean deploy "-Dnexus.url=$($nexusSettings.NEXUS_URL)"
```

Dans Jenkins, fournir `NEXUS_USERNAME` et `NEXUS_PASSWORD` comme credentials, puis remplacer l’URL locale par `-Dnexus.url=<URL_NEXUS>`. Pour un Nexus distant, utiliser HTTPS afin de protéger ces credentials ; HTTP est réservé ici à la boucle locale. Maven envoie automatiquement une version `SNAPSHOT` au dépôt snapshots et une version stable au dépôt releases. Les releases sont immuables : sur la branche `release/*`, mettre à jour la version du POM avant publication et garder une version `SNAPSHOT` sur `development`. Utiliser un compte de déploiement Nexus dédié ; le compte administrateur ne sert pas à publier.

## Analyse SonarQube locale

Le scanner Maven est fixé à la version `5.8.0.7211`. Le projet d’analyse local, privé, utilise la clé `ICE5-G10-foyer`. Le rapport JaCoCo XML est importé explicitement. Les secrets Sonar ne doivent figurer ni dans le POM, ni dans une commande, ni dans Git.

Après avoir chargé les variables MySQL de test et choisi Java 17 comme indiqué ci-dessus, charger le token d’analyse depuis le fichier local ignoré `.env.sonar.local` :

```powershell
$sonarSettings = ConvertFrom-StringData (Get-Content .env.sonar.local -Raw)
$env:SONAR_HOST_URL = $sonarSettings.SONAR_HOST_URL
$env:SONAR_TOKEN = $sonarSettings.SONAR_TOKEN
.\mvnw.cmd -B clean verify sonar:sonar -Dsonar.qualitygate.wait=true "-Dsonar.java.jdkHome=$env:JAVA_HOME"
```

Le serveur local est accessible sur `http://127.0.0.1:9000`. Le token est limité à l’analyse de ce projet ; conserver les credentials d’administration séparés des credentials Jenkins utilisés pour les analyses. Le fichier local n’est pas chargé automatiquement par Maven et ne doit pas être partagé. Le scanner utilise son JRE provisionné pour l’analyse ; le projet reste compilé et testé avec Java 17.

Le tableau Sonar du projet local affiche `main`, alors que le clone peut être sur `feature/tests-foyer`. Une analyse du clone ne fusionne ni ne publie une branche Git. Le passage du quality gate ne dispense pas de lire les problèmes du code global, notamment lors d’une première analyse.

Les corrections d’entrée API utilisent des DTO explicites. Les routes et les champs scalaires restent les mêmes ; les identifiants numériques fournis à la création sont ignorés, et ceux des mises à jour sont conservés. Les relations déjà acceptées utilisent seulement leurs identifiants sous les propriétés existantes, par exemple `"foyer":{"idFoyer":7}`. Les autres champs d’un objet imbriqué ne sont pas écrits en base. Les références malformées renvoient HTTP 400. Les propriétés Foyer/Chambre déjà ignorées restent ignorées.

La validité d’une réservation (`estValide`) est calculée côté serveur et reste présente dans les réponses. Un client ne peut plus la changer dans le corps de la requête de mise à jour : la valeur stockée est préservée. Une entité absente dans les recherches par identifiant renvoie HTTP 404. Les tests `RequestDtoControllerTest` et `MissingEntityServiceTest` vérifient ces corrections en complément des huit tests CRUD individuels.

La commande d’analyse, les résultats initiaux, les corrections, les tests et les résultats suivants sont conservés dans la trace du projet, hors du dépôt Git. Aucune règle n’est désactivée et aucun fichier source n’est exclu pour faire passer l’analyse.

## Pipeline Jenkins

Le `Jenkinsfile` cible un agent Windows séparé du contrôleur Jenkins Docker. Le nœud Windows `Foyer-Jenkins` porte le label `foyer-windows`, dispose d’un exécuteur et tourne avec Java 21 ; l’outil JDK Jenkins `foyer-jdk17` sélectionne Java 17 pour compiler et tester l’application. Git et `mvnw.cmd` sont utilisés sur cet agent. MySQL (`127.0.0.1:3306`), SonarQube (`127.0.0.1:9000`) et Nexus (`127.0.0.1:8081`) doivent être démarrés sur le même PC.

Créer ces credentials Jenkins avec les identifiants exacts : `foyer-github-read` (clé SSH de lecture seule pour le dépôt), `foyer-mysql-test-password` (mot de passe du compte MySQL `foyer_test`), `foyer-sonar-token` (token d’analyse) et `foyer-nexus-deploy` (credential nom/mot de passe du compte de déploiement). Aucun secret ne se trouve dans le dépôt.

Pour le premier job, utiliser un pipeline avec script inline en copiant le contenu du `Jenkinsfile` ; il fait lui-même le checkout explicite de `development`. Une fois ce fichier validé et publié, le job pourra passer à « Pipeline script from SCM » avec ce dépôt, la branche `development` et le chemin `Jenkinsfile`.

Le pipeline compile, exécute les tests et la couverture, attend le quality gate Sonar avant le déploiement Maven vers Nexus, puis archive le JAR et les rapports JaCoCo après succès. Le premier build du job local `ICE5-G10-foyer` a réussi : 21 tests publiés dans JUnit, aucun échec ni test ignoré, gate Sonar passé et JAR Nexus identique au JAR archivé par Jenkins. La phase Maven `deploy` relance les tests avec le même compte MySQL dédié ; aucun test n’est désactivé. Cette validation utilise le Jenkinsfile candidat chargé en script inline et les sources de `development` ; publier le Jenkinsfile après revue avant de passer le job en configuration SCM.

Après un redémarrage du PC, démarrer les services Docker nécessaires puis relancer le nœud Windows local avec le script préparé hors du dépôt :

```powershell
& (Join-Path ([Environment]::GetFolderPath('Desktop')) 'Foyer-Jenkins\Start-Agent.ps1')
```

Le helper réutilise le processus existant si son identité est confirmée. Aucun service Windows ni tâche planifiée ne démarre automatiquement ce nœud. Les journaux de connexion restent dans `Foyer-Jenkins/logs/` ; les secrets et la configuration locale restent hors des fichiers versionnés.

## Image Docker locale

Construire le JAR Spring Boot avec `mvnw.cmd clean verify` et les paramètres MySQL de test décrits plus haut, ou récupérer le JAR SNAPSHOT archivé par Jenkins dans `target/`. Depuis la racine du projet, construire l’image.

```powershell
docker build -t foyer-app:local .
```

L’image utilise Java 17 et exécute l’application sans privilèges root. Le contexte Docker contient uniquement les fichiers de construction et le JAR. Configurer MySQL au démarrage du conteneur avec les variables Spring.

Sur ce poste, créer une fois le réseau local et y connecter le conteneur MySQL existant.

```powershell
docker network create foyer-app-net
docker network connect foyer-app-net foyer-mysql
```

Lancer l’application avec les identifiants MySQL du fichier local ignoré par Git.

```powershell
$db = ConvertFrom-StringData (Get-Content '.env.local' -Raw)
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://foyer-mysql:3306/$($db.MYSQL_DATABASE)?serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME = $db.MYSQL_USER
$env:SPRING_DATASOURCE_PASSWORD = $db.MYSQL_PASSWORD
docker run -d --name foyer-app-local --network foyer-app-net --publish 127.0.0.1:18082:8082 --env SPRING_DATASOURCE_URL --env SPRING_DATASOURCE_USERNAME --env SPRING_DATASOURCE_PASSWORD --env SPRING_JPA_HIBERNATE_DDL_AUTO=none foyer-app:local
Invoke-WebRequest 'http://127.0.0.1:18082/tpFoyer17/api/foyers/getAll'
```

Le démarrage utilise la base locale déjà préparée. Le port 18082 est accessible sur le PC et Swagger se trouve sous `/tpFoyer17/swagger-ui/index.html`.

### Notifications par email

Dans **Manage Jenkins → System → E-mail Notification**, configurer le serveur SMTP et son port. Pour un serveur externe, utiliser les paramètres TLS et l’authentification du fournisseur. Configurer l’adresse d’expédition dans **Jenkins Location**. Les identifiants SMTP restent dans Jenkins.

Pour la démonstration locale, le contrôleur et Mailpit partagent un réseau Docker. Le serveur SMTP est `foyer-mailpit` sur le port `1025`, et la boîte de test est accessible à l’adresse `http://127.0.0.1:18025`. Mailpit capture les messages dans cette boîte locale.

Dans **Build with Parameters**, renseigner `NOTIFICATION_EMAIL` avec une adresse unique. Utiliser `foyer-notify@example.test` avec Mailpit. Le message contient le résultat, le numéro et le lien du build. Si le champ est vide, Jenkins n’envoie aucun message. Un échec SMTP est consigné et le résultat du build est conservé.

## Publication Docker Hub avec Jenkins

Après les tests, le quality gate SonarQube et la publication Nexus, `DOCKER BUILD` construit l’image avec le JAR Maven et le `Dockerfile` du dépôt. Le tag reprend le numéro du build Jenkins. Le label OCI `org.opencontainers.image.revision` indique le SHA Git complet. L’agent Windows utilise le moteur Linux de Docker Desktop.

Laisser `DOCKERHUB_REPOSITORY` vide pour obtenir l’image locale `foyer-app:<BUILD_NUMBER>`. Pour publier, utiliser **Build with Parameters**, puis indiquer un dépôt Docker Hub existant au format `namespace/repository`. Créer au préalable le credential Jenkins `foyer-dockerhub` de type **Username with password**. Saisir le nom du compte Docker Hub et un jeton avec droits de lecture et d’écriture.

`DOCKER HUB PUSH` publie le tag du numéro de build et le tag du SHA Git complet. Jenkins récupère ensuite le tag SHA depuis Docker Hub et vérifie que l’identifiant de l’image correspond au résultat du build. Le digest affiché permet de retrouver précisément l’image pour le déploiement suivant.

## Interface Angular

Démarrer l’API Spring Boot et MySQL avec la configuration locale décrite plus haut. L’API Foyer doit répondre sur `http://127.0.0.1:8082/tpFoyer17/api/foyers/getAll`.

```powershell
cd frontend
npm ci
npm start
```

Ouvrir [Foyer Campus](http://127.0.0.1:4200). Le serveur Angular transmet les requêtes Foyer à l’API Spring Boot via `src/proxy.conf.json`. La page permet de rechercher, ajouter, modifier et supprimer des foyers. Depuis `frontend`, exécuter `npm run build` pour compiler les fichiers statiques.

Dans Jenkins, l’étape **BUILD ANGULAR** exécute `npm ci` puis `npm run build` dans `frontend/`. Elle archive les fichiers statiques de `dist/foyer-ui/browser/` avec leurs empreintes. Installer Node.js 24 sur l’agent Windows. Si Node.js ne figure pas dans son PATH, définir la variable d’environnement `FOYER_NODEJS_HOME` sur le nœud Jenkins avec le dossier contenant `node.exe` et `npm.cmd`.

### Frontend Angular sur EKS

L’image du frontend contient les fichiers Angular compilés et Nginx. Le service Kubernetes `foyer-ui` expose le port TCP 30080 du worker EKS. Nginx transmet les appels `/tpFoyer17/api/foyers/` au service interne `foyer`. L’interface et les opérations CRUD sont publiques, en HTTP, pour les données de démonstration.

Jenkins construit et publie les images backend et frontend dans le même dépôt Docker Hub. Les tags du frontend commencent par `frontend-`. Le déploiement utilise leurs digests vérifiés. L’adresse publique courante est archivée dans `target/foyer-public-url.txt`. La configuration du NodePort et de sa règle Terraform est décrite dans [terraform/README.md](terraform/README.md).
