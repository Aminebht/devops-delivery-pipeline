# Projet DevOps Foyer

Projet du groupe 10, composé de 4 étudiants. Ce dépôt contient la base Spring fournie pour la gestion des foyers universitaires.

## Base technique

- Java 17 et Spring Boot 3.1.3.
- Maven Wrapper 3.9.4.
- Spring Web, Spring Data JPA et MySQL.
- API REST pour Foyer, Bloc, Chambre, Étudiant, Réservation et Université.
- Documentation Swagger/OpenAPI.

Les sources applicatives proviennent de l’archive `tpFoyer.zip` partagée par l’enseignante. L’import initial conserve leur comportement. Le seul test fourni est un test de chargement du contexte Spring ; les fonctionnalités n’ont pas encore été validées par exécution.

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
