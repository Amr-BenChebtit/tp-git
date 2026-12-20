pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Build') {
            steps {
                dir('vulnerable-app') {
                    sh 'chmod +x mvnw && ./mvnw -B -ntp clean package'
                }
            }
        }

        // SAST : le code est analyse par SonarQube. L'URL et le token viennent
        // de la configuration Jenkins du serveur nomme 'SonarQube'.
        stage('Analyse SonarQube') {
            steps {
                dir('vulnerable-app') {
                    withSonarQubeEnv('SonarQube') {
                        sh './mvnw -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:5.2.0.4988:sonar'
                    }
                }
            }
        }

        // Attend le resultat envoye par le webhook SonarQube.
        stage('Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'vulnerable-app/target/*.jar', fingerprint: true
            echo 'Pipeline reussi : Quality Gate valide'
        }
        failure {
            echo 'Pipeline en echec : consulter les logs et le tableau de bord SonarQube'
        }
    }
}
