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

        stage('Deploy to Oracle VM') {
            when {
                expression {
                    def host = env.ORACLE_VM_HOST
                    return host != null && !host.trim().isEmpty()
                }
            }
            steps {
                withCredentials([
                    sshUserPrivateKey(
                        credentialsId: 'oracle-vm-ssh-key',
                        keyFileVariable: 'ORACLE_SSH_KEY',
                        usernameVariable: 'ORACLE_SSH_USER'
                    ),
                    file(
                        credentialsId: 'oracle-vm-known-hosts',
                        variable: 'ORACLE_KNOWN_HOSTS'
                    )
                ]) {
                    bat '''
                        @echo off
                        ssh -i "%ORACLE_SSH_KEY%" -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes -o UserKnownHostsFile="%ORACLE_KNOWN_HOSTS%" -o ConnectTimeout=20 "%ORACLE_SSH_USER%@%ORACLE_VM_HOST%" "cd ~/instrument-guide && git pull --ff-only origin main && docker compose --env-file .env -f compose.production.yaml up -d --build --remove-orphans && docker compose --env-file .env -f compose.production.yaml ps"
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
