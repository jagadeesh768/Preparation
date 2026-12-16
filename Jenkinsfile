pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    stages {
        stage('Backend test and package') {
            steps {
                bat 'gradlew.bat --no-daemon clean test bootJar'
            }
        }

        stage('API gateway build') {
            steps {
                bat 'gradlew.bat -p api-gateway --no-daemon build'
            }
        }

        stage('Frontend build') {
            steps {
                dir('frontend') {
                    bat 'npm ci'
                    bat 'npm run build'
                }
            }
        }

        stage('Deploy locally with Docker Compose') {
            environment {
                APP_HTTP_PORT = '8082'
            }
            when {
                expression {
                    def enabled = env.LOCAL_CD_ENABLED
                    return enabled != null && enabled.equalsIgnoreCase('true')
                }
            }
            steps {
                withCredentials([
                    string(credentialsId: 'instrument-guide-openai-api-key', variable: 'OPENAI_API_KEY'),
                    string(credentialsId: 'instrument-guide-postgres-password', variable: 'POSTGRES_PASSWORD'),
                    string(credentialsId: 'instrument-guide-mongodb-root-password', variable: 'MONGODB_ROOT_PASSWORD'),
                    string(credentialsId: 'instrument-guide-mongodb-app-password', variable: 'MONGODB_APP_PASSWORD')
                ]) {
                    bat '''
                        @echo off
                        docker compose --project-name instrument-guide-local --env-file .env.production.example -f compose.production.yaml up -d --build --remove-orphans
                        if errorlevel 1 exit /b 1
                        docker compose --project-name instrument-guide-local --env-file .env.production.example -f compose.production.yaml ps
                        if errorlevel 1 exit /b 1
                    '''
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'build/libs/*.jar,api-gateway/build/libs/*.jar,frontend/dist/**',
                    fingerprint: true
        }
    }
}
