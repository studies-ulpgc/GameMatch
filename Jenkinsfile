pipeline {
    agent any

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Preparar entorno') {
            steps {
                sh 'chmod +x gradlew'
                sh 'test -f local.properties || printf "IGDB_CLIENT_ID=dummy_id\\nIGDB_CLIENT_SECRET=dummy_secret\\n" > local.properties'
            }
        }
        stage('Tests y Cobertura (JaCoCo)') {
            steps {
                sh './gradlew testDebugUnitTest jacocoTestReport'
            }
        }
        stage('Análisis Estático (SonarQube)') {
            steps {
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                    sh './gradlew sonar -Dsonar.token=$SONAR_TOKEN'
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