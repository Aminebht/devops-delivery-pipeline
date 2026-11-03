pipeline {
    agent { label 'foyer-windows' }

    tools {
        jdk 'foyer-jdk17'
    }

    options {
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        timeout(time: 20, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        FOYER_TEST_DB_HOST = '127.0.0.1'
        FOYER_TEST_DB_PORT = '3306'
        NEXUS_URL = 'http://127.0.0.1:8081'
        SONAR_HOST_URL = 'http://127.0.0.1:9000'
    }

    stages {
        stage('CHECKOUT GIT') {
            steps {
                checkout([
                    $class: 'GitSCM',
                    branches: [[name: '*/development']],
                    userRemoteConfigs: [[
                        credentialsId: 'foyer-github-read',
                        url: 'git@github.com:Aminebht/ICE5-G10-foyer.git'
                    ]]
                ])
            }
        }

        stage('BUILD') {
            steps {
                bat '@call mvnw.cmd -B -ntp clean compile'
            }
        }

        stage('TESTS AND COVERAGE') {
            environment {
                FOYER_TEST_DB_PASSWORD = credentials('foyer-mysql-test-password')
            }
            steps {
                bat '@call mvnw.cmd -B -ntp verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: false
                }
            }
        }

        stage('SONAR QUALITY GATE') {
            environment {
                SONAR_TOKEN = credentials('foyer-sonar-token')
            }
            steps {
                bat '@call mvnw.cmd -B -ntp sonar:sonar -Dsonar.qualitygate.wait=true -Dsonar.java.jdkHome="%JAVA_HOME%"'
            }
        }

        stage('PUBLISH TO NEXUS') {
            environment {
                FOYER_TEST_DB_PASSWORD = credentials('foyer-mysql-test-password')
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'foyer-nexus-deploy', usernameVariable: 'NEXUS_USERNAME', passwordVariable: 'NEXUS_PASSWORD')]) {
                    bat '@call mvnw.cmd -B -ntp -s config/maven-settings.xml deploy -Dnexus.url=%NEXUS_URL%'
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'target/*.jar, target/site/jacoco/**', fingerprint: true
        }
    }
}
