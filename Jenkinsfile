pipeline {
    agent any

    environment {
        ANDROID_HOME = '/opt/android-sdk'
        PATH = "/opt/android-sdk/cmdline-tools/latest/bin:/opt/android-sdk/platform-tools:${env.PATH}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Preparar entorno') {
            steps {
                sh 'chmod +x gradlew'
                sh 'test -f local.properties || printf "sdk.dir=/opt/android-sdk\\nIGDB_CLIENT_ID=dummy_id\\nIGDB_CLIENT_SECRET=dummy_secret\\n" > local.properties'
            }
        }
        stage('Tests y Cobertura (JaCoCo)') {
            steps {
                sh './gradlew testDebugUnitTest jacocoTestReport'
            }
        }
        stage('Análisis Estático (SonarQube)') {
            steps {
                script {
                    def sonarUp = sh(script: 'curl -s -f http://host.docker.internal:9000/api/system/status > /dev/null', returnStatus: true) == 0
                    if (sonarUp) {
                        withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                            sh './gradlew sonar -Dsonar.host.url=http://host.docker.internal:9000 -Dsonar.token=$SONAR_TOKEN'
                        }
                    } else {
                        echo 'SonarQube local no activo en host.docker.internal:9000; se omite auditoría remota.'
                    }
                }
            }
        }
        stage('Empaquetar APK Demo') {
            steps {
                sh './gradlew assembleDebug'
                archiveArtifacts artifacts: 'app/build/outputs/apk/debug/*.apk', fingerprint: true
            }
        }
    }
}