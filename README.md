# TP Intégration SonarQube

## Introduction

Ce TP met en place une analyse SAST (analyse statique de la sécurité du code) avec SonarQube, puis l'intègre dans un pipeline Jenkins : à chaque exécution, le projet est compilé, analysé, et le pipeline vérifie le Quality Gate.

Chaîne : GitHub → Jenkins (pipeline multibranche tp-git) → Maven et SonarScanner → SonarQube (Docker) → Quality Gate.

## Le projet analysé

C'est un petit projet Maven qui contient des failles volontaires. Il est seulement analysé, jamais déployé.

- **UserRepository** : injection SQL (saisie concaténée dans la requête) et mot de passe en dur (valeur fictive).
- **SearchServlet** : XSS (paramètre affiché dans la page sans échappement) et exception ignorée.
- **SystemTools** : injection de commande, hachage MD5, jeton de session prévisible et comparaison de chaînes avec ==.

## Mise en place

### SonarQube avec Docker

```bash
docker network create devops-tp
docker network connect devops-tp jenkins
docker run -d --name sonarqube --network devops-tp \
  -p 127.0.0.1:9000:9000 -v sonarqube_data:/opt/sonarqube/data \
  sonarqube:community
```

SonarQube et Jenkins sont sur le même réseau Docker : Jenkins joint le serveur à l'adresse http://sonarqube:9000. La mémoire des processus Java de SonarQube a aussi été limitée, car le PC n'a que 8 Go de RAM.

### Token dans Jenkins

![Figure 1](captures/01-credentials.png)

*Figure 1 — Le token d'analyse généré dans SonarQube est enregistré dans Jenkins comme « Secret text », avec l'identifiant sonar-token.*

### Serveur SonarQube dans Jenkins

![Figure 2](captures/02-config-sonarqube.png)

*Figure 2 — Administrer Jenkins > System : serveur nommé SonarQube, son adresse et le token (plugin SonarQube Scanner).*

## Le Jenkinsfile

```groovy
stage('Build') {
    steps {
        dir('vulnerable-app') {
            sh 'chmod +x mvnw && ./mvnw -B -ntp clean package'
        }
    }
}
stage('Analyse SonarQube et Quality Gate') {
    steps {
        dir('vulnerable-app') {
            withSonarQubeEnv('SonarQube') {
                sh '''./mvnw -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:5.2.0.4988:sonar \
                    -Dsonar.qualitygate.wait=true -Dsonar.qualitygate.timeout=300'''
            }
        }
    }
}
```

- **Build** : compile le projet et crée le jar avec Maven Wrapper, donc sans installer Maven dans Jenkins.
- **Analyse SonarQube et Quality Gate** : withSonarQubeEnv fournit l'adresse et le token sans les écrire dans le code. Avec sonar.qualitygate.wait=true, l'étape attend le résultat et échoue si le Quality Gate est refusé.

## Exécution du pipeline

![Figure 3](captures/03-stages.png)

*Figure 3 — Les deux exécutions : #1 interrompue, #2 réussie.*

Le build #1 a compilé et analysé le projet, mais il attendait ensuite un webhook de SonarQube, qui bloque par défaut les adresses de réseau privé. Il a été interrompu au bout de 10 minutes. Avec sonar.qualitygate.wait, le webhook n'est plus nécessaire.

![Figure 4](captures/04-build-2.png)

*Figure 4 — Build #2 : toutes les étapes sont réussies.*

![Figure 5](captures/05-console.png)

*Figure 5 — Console du build #2 : rapport envoyé, QUALITY GATE STATUS: PASSED, puis BUILD SUCCESS.*

## Résultats de l'analyse

![Figure 6](captures/06-tableau-de-bord.png)

*Figure 6 — Tableau de bord du projet : sécurité notée D, fiabilité notée D, maintenabilité notée A.*

![Figure 7](captures/07-issues.png)

*Figure 7 — Liste des issues : 7 au total, pour 1 h 45 de correction estimée.*

| Fichier | Problème signalé | Gravité | Correction |
|---|---|---|---|
| SystemTools, ligne 18 | Hachage faible (MD5) | High | Utiliser bcrypt ou Argon2 pour les mots de passe |
| SystemTools, ligne 23 | Nouveau Random à chaque appel | High | Garder une seule instance |
| SystemTools, ligne 23 | Aléatoire prévisible | Medium | Utiliser SecureRandom |
| UserRepository, ligne 21 | Requête SQL construite avec la saisie | Medium | Utiliser un PreparedStatement |
| SystemTools, ligne 28 | Chaînes comparées avec == | Medium | Utiliser equals() |
| SearchServlet, ligne 18 | IOException non traitée | Low | Traiter l'exception dans le servlet |
| SystemTools, ligne 13 | Commande dépendante du PATH | Low | Éviter le shell et donner le chemin complet |

### Injection SQL

![Figure 8](captures/08-injection-sql.png)

*Figure 8 — Règle java:S2077 : la variable name est concaténée dans la requête.*

Si l'utilisateur saisit `' OR '1'='1`, la condition devient toujours vraie. Avec un PreparedStatement, la saisie reste une simple valeur et ne peut plus modifier la requête.

### Failles non signalées

SonarQube n'a signalé ni la XSS, ni le mot de passe en dur, ni l'exception ignorée. Pour l'injection de commande, il signale seulement l'usage du PATH. Le tableau de bord le précise : l'édition Community ne recherche pas les injections critiques (SQL, XSS, etc.). Pour la requête SQL, il signale donc une construction risquée, sans suivre la saisie de l'utilisateur jusqu'à la requête.

### Pourquoi le Quality Gate est validé

![Figure 9](captures/09-quality-gate.png)

*Figure 9 — Sonar way, le Quality Gate par défaut : toutes les conditions portent sur le nouveau code.*

Le Quality Gate est validé malgré les 7 issues, car il ne juge que le nouveau code. Les failles étaient déjà là lors de la première analyse, qui sert de référence. Un Quality Gate validé ne veut donc pas dire que le projet est sûr : il faut aussi lire l'onglet Overall Code.

## Fichiers

- [Jenkinsfile](Jenkinsfile) : le pipeline
- [vulnerable-app/](vulnerable-app) : le projet analysé
- [captures/](captures) : les captures d'exécution
- [Rapport (Word)](<rapport/Rapport TP Integration SonarQube.docx>)
