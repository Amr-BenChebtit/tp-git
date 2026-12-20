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
        // qualitygate.wait : l'etape attend le Quality Gate et echoue s'il est refuse.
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
