pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    parameters {
        booleanParam(name: 'SIMULER_ECHEC', defaultValue: false,
                     description: 'Fait echouer le build pour tester la notification Slack d echec')
    }

    environment {
        SLACK_CHANNEL = '#jenkins'
    }

    stages {
        stage('Info') {
            steps {
                echo "Building branch: ${env.BRANCH_NAME} (build #${env.BUILD_NUMBER})"
                slackSend(channel: env.SLACK_CHANNEL, color: '#439FE0',
                          message: "DEMARRAGE : ${env.JOB_NAME} #${env.BUILD_NUMBER} (<${env.BUILD_URL}|Ouvrir>)")
            }
        }

        stage('Compile') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'rm -rf build && mkdir -p build && javac -d build *.java'
                    } else {
                        bat 'if exist build rmdir /s /q build & mkdir build & javac -d build *.java'
                    }
                }
            }
        }

        // Echec volontaire, uniquement si la case SIMULER_ECHEC est cochee.
        stage('Test echec') {
            when { expression { params.SIMULER_ECHEC } }
            steps {
                error 'Echec simule pour tester la notification Slack'
            }
        }

        stage('Package') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'jar cf tp-git.jar -C build .'
                    } else {
                        bat 'jar cf tp-git.jar -C build .'
                    }
                }
            }
        }

        // Runs only on master: shows that each branch can behave differently.
        stage('Deploy') {
            when { branch 'master' }
            steps {
                echo 'Deploying from master (simulated)...'
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'tp-git.jar', fingerprint: true
            echo "Branch ${env.BRANCH_NAME}: SUCCESS"
            slackSend(channel: env.SLACK_CHANNEL, color: 'good',
                      message: "SUCCES : ${env.JOB_NAME} #${env.BUILD_NUMBER} en ${currentBuild.durationString} (<${env.BUILD_URL}|Ouvrir>)")
        }
        failure {
            echo "Branch ${env.BRANCH_NAME}: FAILED - check the Compile stage log"
            slackSend(channel: env.SLACK_CHANNEL, color: 'danger',
                      message: "ECHEC : ${env.JOB_NAME} #${env.BUILD_NUMBER} en ${currentBuild.durationString} (<${env.BUILD_URL}|Ouvrir>)")
        }
    }
}
