pipeline {
    agent any

    environment {
        APP_NAME = 'skincare-store-api'
        PORT = '8089' // Changed from 8080 to 8089 to avoid port conflicts
    }

    stages {
        stage('Checkout') {
            steps {
                git branch: 'main',
                        credentialsId: 'github-creds',
                        url: 'https://github.com/genz-Dev-dev/skinCareStoreApi.git'
            }
        }

        stage('Build Docker Image') {
            steps {
                echo 'Building Docker image with Java 25 multi-stage build...'
                sh "docker build -t ${APP_NAME}:latest ."
            }
        }

        stage('Deploy Container') {
            steps {
                echo 'Stopping existing container if running...'
                sh "docker rm -f ${APP_NAME} || true"

                echo 'Starting new container...'
                sh "docker run -d --name ${APP_NAME} -p ${PORT}:8080 ${APP_NAME}:latest"
            }
        }
    }

    post {
        success {
            echo "Application successfully built and deployed on port ${PORT}!"
        }
        failure {
            echo 'Pipeline failed. Check the logs above.'
        }
    }
}