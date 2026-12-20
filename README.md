# TP Intégration Slack

## Introduction

Ce TP relie un pipeline Jenkins à Slack : à chaque exécution, Jenkins envoie un message dans le canal #jenkins au démarrage, puis en cas de succès ou d'échec. Le travail est sur la branche SlackPipeLine-BenChebtitAmr du dépôt tp-git.

Chaîne : GitHub → Jenkins (pipeline multibranche tp-git) → plugin Slack Notification → application Slack « Jenkins TP » → canal #jenkins.

Environnement : Jenkins 2.528.2 (JDK 21) dans un conteneur Docker, plugin Slack Notification 795. Le projet est en Java simple, compilé avec javac, sans Maven.

## Mise en place

### Application Slack

Dans l'espace de travail DevOps, une application « Jenkins TP » a été créée sur api.slack.com avec un bot, jenkins-tp, et une seule permission : chat:write (envoyer des messages). Après l'installation, Slack fournit un Bot User OAuth Token. Le bot a ensuite été ajouté au canal avec /invite @jenkins-tp.

### Token dans Jenkins

![Figure 1](captures/01-credential.png)

*Figure 1 — Le token est enregistré dans Jenkins comme « Secret text », avec l'identifiant slack-token.*

Le token n'apparaît ni dans le Jenkinsfile ni dans le dépôt : le dépôt est public, et toute personne ayant le token pourrait écrire dans Slack à la place du bot.

### Configuration du plugin

![Figure 2](captures/02-config-slack.png)

*Figure 2 — Administrer Jenkins > System > Slack : workspace, credential, canal par défaut et option « Custom slack app bot user ». Test Connection affiche Success.*

L'option « Custom slack app bot user » est nécessaire car le token est celui d'un bot, et non celui de l'ancienne intégration Jenkins de Slack.

## Le Jenkinsfile

Le pipeline reprend celui du TP multibranche et y ajoute les notifications :

- **Info** : affiche la branche et envoie le message DEMARRAGE (bleu).
- **Compile** : compile les fichiers .java avec javac.
- **Test echec** : ne s'exécute que si le paramètre SIMULER_ECHEC est coché ; il provoque une erreur volontaire.
- **Package** : crée tp-git.jar.
- **Deploy** : réservé à la branche master, donc ignoré ici.
- **post** : envoie SUCCES (vert) ou ECHEC (rouge) selon le résultat.

```groovy
post {
    success {
        archiveArtifacts artifacts: 'tp-git.jar', fingerprint: true
        slackSend(channel: env.SLACK_CHANNEL, color: 'good',
                  message: "SUCCES : ${env.JOB_NAME} #${env.BUILD_NUMBER} ...")
    }
    failure {
        slackSend(channel: env.SLACK_CHANNEL, color: 'danger',
                  message: "ECHEC : ${env.JOB_NAME} #${env.BUILD_NUMBER} ...")
    }
}
```

Le bloc post s'exécute après toutes les étapes, même quand l'une d'elles échoue. C'est donc le bon endroit pour notifier un échec. Chaque message contient le nom du job, le numéro du build et un lien vers Jenkins ; les messages de fin ajoutent la durée.

## Exécution et résultats

![Figure 3](captures/04-stages.png)

*Figure 3 — Les trois exécutions de la branche : #1 et #2 réussies, #3 en échec volontaire.*

### Build réussi

![Figure 4](captures/05-build-2-succes.png)

*Figure 4 — Build #2 : compilation, création du jar, puis envoi du message Slack dans Post Actions.*

![Figure 5](captures/06-console-succes.png)

*Figure 5 — Console du build #2 : slackSend avec color: good, puis Finished: SUCCESS.*

### Build en échec

![Figure 6](captures/03-parametre-echec.png)

*Figure 6 — Lancement du build #3 avec SIMULER_ECHEC coché.*

![Figure 7](captures/07-build-3-echec.png)

*Figure 7 — Build #3 : l'étape Test echec échoue, Package et Deploy sont ignorées, mais Post Actions s'exécute.*

![Figure 8](captures/08-console-echec.png)

*Figure 8 — Console du build #3 : slackSend avec color: danger, puis Finished: FAILURE.*

Le paramètre permet de tester la notification d'échec sans casser le code : le projet de la branche compile toujours sans erreur.

### Messages reçus dans Slack

![Figure 9](captures/09-slack-messages.png)

*Figure 9 — Canal #jenkins : message de test, puis DEMARRAGE des builds #2 et #3, SUCCES du #2 et ECHEC du #3.*

La durée est suivie de « and counting » parce que le message part pendant le bloc post, alors que le build n'est pas encore terminé.

## Difficultés rencontrées

- **Build #1 sans message** : il a démarré automatiquement avant la configuration de Slack. La console indiquait que le credential était introuvable, mais le build a réussi : une erreur de slackSend ne fait pas échouer le pipeline.
- **Attente de 16 minutes au build #1** : Jenkins interroge GitHub sans compte, avec une limite de 60 requêtes par heure, et met les builds en pause pour la respecter. Les builds #2 et #3 ont duré moins d'une minute.
- **Erreur 403 à la création du credential** : « No valid crumb » : la session Jenkins avait expiré pendant que le formulaire était ouvert. Il a suffi de se reconnecter et de le remplir à nouveau.

## Conclusion

L'intégration fonctionne : le démarrage, le succès et l'échec d'un build arrivent dans #jenkins sans avoir à ouvrir Jenkins. Le projet compile sans erreur et le token reste protégé dans Jenkins.

## Fichiers

- [Jenkinsfile](Jenkinsfile) : le pipeline
- [captures/](captures) : les captures d'exécution
- [Rapport (Word)](<rapport/Rapport TP Integration Slack.docx>)
