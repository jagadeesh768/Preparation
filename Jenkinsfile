pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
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
    }

    post {
        success {
            archiveArtifacts artifacts: 'build/libs/*.jar,api-gateway/build/libs/*.jar,frontend/dist/**',
                    fingerprint: true
        }
    }
}
