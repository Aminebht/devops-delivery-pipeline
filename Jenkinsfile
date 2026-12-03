pipeline {
    agent { label 'foyer-windows' }

    tools {
        jdk 'foyer-jdk17'
    }

    options {
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        timeout(time: params.DEPLOY_TO_EKS ? 45 : 20, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    parameters {
        string(name: 'NOTIFICATION_EMAIL', defaultValue: '', description: 'Optional email address for the final build result.')
        string(name: 'DOCKERHUB_REPOSITORY', defaultValue: '', description: 'Optional Docker Hub namespace/repository; empty builds a local-only image.')
        booleanParam(name: 'DEPLOY_TO_EKS', defaultValue: false, description: 'Run the reviewed Terraform plan and deploy the verified Docker Hub image to the Learner Lab EKS cluster.')
        booleanParam(name: 'EKS_APPROVE_CREATE', defaultValue: false, description: 'Allow Terraform to create the approved EKS cluster and one worker if both are absent.')
    }

    // Start a build when GitHub's push webhook reaches Jenkins at /github-webhook/ (exposed through ngrok).
    triggers {
        githubPush()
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
                script {
                    if (params.DEPLOY_TO_EKS && !params.DOCKERHUB_REPOSITORY?.trim()) {
                        error('DEPLOY_TO_EKS requires DOCKERHUB_REPOSITORY.')
                    }
                    if (params.EKS_APPROVE_CREATE && !params.DEPLOY_TO_EKS) {
                        error('EKS_APPROVE_CREATE requires DEPLOY_TO_EKS.')
                    }
                }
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

        stage('BUILD ANGULAR') {
            steps {
                dir('frontend') {
                    script {
                        def nodeHome = env.FOYER_NODEJS_HOME?.trim()
                        withEnv(nodeHome ? ["PATH+NODEJS=${nodeHome}"] : []) {
                            bat '@node --version'
                            bat '@call npm.cmd ci --no-audit --no-fund'
                            bat '@call npm.cmd run build'
                        }
                    }
                }
                archiveArtifacts artifacts: 'frontend/dist/foyer-ui/browser/**', fingerprint: true, allowEmptyArchive: false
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

        stage('DOCKER BUILD') {
            steps {
                powershell(script: '''
                    $ErrorActionPreference = 'Stop'
                    $repository = $env:DOCKERHUB_REPOSITORY
                    if (-not [string]::IsNullOrEmpty($repository) -and $repository -cnotmatch '^[a-z0-9]+([._-][a-z0-9]+)*/[a-z0-9]+([._-][a-z0-9]+)*$') {
                        throw 'DOCKERHUB_REPOSITORY must be lowercase namespace/repository.'
                    }
                    $revision = (& git.exe rev-parse HEAD).Trim()
                    if ($LASTEXITCODE -ne 0 -or $revision -cnotmatch '^[0-9a-fA-F]{40}$') {
                        throw 'The checkout did not provide a full Git revision.'
                    }
                    if ($env:BUILD_NUMBER -cnotmatch '^\\d+$') {
                        throw 'Jenkins BUILD_NUMBER must be numeric.'
                    }
                    $revision = $revision.ToLowerInvariant()
                    $buildNumber = $env:BUILD_NUMBER
                    $imageRepository = if ([string]::IsNullOrEmpty($repository)) { 'foyer-app' } else { $repository }
                    $docker = Join-Path $env:ProgramFiles 'Docker\\Docker\\resources\\bin\\docker.exe'
                    $env:DOCKER_HOST = 'npipe:////./pipe/dockerDesktopLinuxEngine'
                    if (-not (Test-Path -LiteralPath $docker -PathType Leaf)) {
                        throw 'Docker Desktop CLI was not found at its standard Windows path.'
                    }
                    if (-not (Test-Path -LiteralPath 'target\\tpFoyer-17-0.0.1-SNAPSHOT.jar' -PathType Leaf)) {
                        throw 'The tested Maven JAR expected by the Dockerfile is missing.'
                    }
                    $env:Path = (Split-Path -Parent $docker) + ';' + $env:Path
                    & $docker --host $env:DOCKER_HOST build --file Dockerfile --label "org.opencontainers.image.revision=$revision" --tag "${imageRepository}:$buildNumber" .
                    if ($LASTEXITCODE -ne 0) { throw 'Docker image build failed.' }
                    if (-not (Test-Path -LiteralPath 'frontend/dist/foyer-ui/browser/index.html' -PathType Leaf)) {
                        throw 'The compiled Angular application is missing.'
                    }
                    & $docker --host $env:DOCKER_HOST build --file frontend/Dockerfile --label "org.opencontainers.image.revision=$revision" --tag "${imageRepository}:frontend-$buildNumber" frontend
                    if ($LASTEXITCODE -ne 0) { throw 'Frontend Docker image build failed.' }
                ''')
            }
        }

        stage('DOCKER HUB PUSH') {
            when {
                expression { params.DOCKERHUB_REPOSITORY != null && params.DOCKERHUB_REPOSITORY != '' }
            }
            steps {
                withCredentials([usernamePassword(credentialsId: 'foyer-dockerhub', usernameVariable: 'DOCKERHUB_USERNAME', passwordVariable: 'DOCKERHUB_TOKEN')]) {
                    powershell(script: '''
                        $ErrorActionPreference = 'Stop'
                        $repository = $env:DOCKERHUB_REPOSITORY
                        if ($repository -cnotmatch '^[a-z0-9]+([._-][a-z0-9]+)*/[a-z0-9]+([._-][a-z0-9]+)*$') {
                            throw 'DOCKERHUB_REPOSITORY must be lowercase namespace/repository.'
                        }
                        $revision = (& git.exe rev-parse HEAD).Trim()
                        if ($LASTEXITCODE -ne 0 -or $revision -cnotmatch '^[0-9a-fA-F]{40}$' -or $env:BUILD_NUMBER -cnotmatch '^\\d+$') {
                            throw 'A full Git revision and numeric Jenkins build number are required.'
                        }
                        $revision = $revision.ToLowerInvariant()
                        $buildNumber = $env:BUILD_NUMBER
                        $docker = Join-Path $env:ProgramFiles 'Docker\\Docker\\resources\\bin\\docker.exe'
                        $env:DOCKER_HOST = 'npipe:////./pipe/dockerDesktopLinuxEngine'
                        if (-not (Test-Path -LiteralPath $docker -PathType Leaf)) {
                            throw 'Docker Desktop CLI was not found at its standard Windows path.'
                        }
                        $tempRoot = [IO.Path]::GetFullPath($env:TEMP).TrimEnd([IO.Path]::DirectorySeparatorChar, [IO.Path]::AltDirectorySeparatorChar)
                        $config = Join-Path $tempRoot ('foyer-docker-' + [guid]::NewGuid().ToString('N'))
                        $configPath = [IO.Path]::GetFullPath($config)
                        $safeConfigPath = ([IO.Path]::GetDirectoryName($configPath) -ieq $tempRoot) -and ([IO.Path]::GetFileName($configPath) -cmatch '^foyer-docker-[0-9a-f]{32}$')
                        if (-not $safeConfigPath) { throw 'Temporary Docker configuration path failed validation.' }
                        try {
                            New-Item -ItemType Directory -Path $config | Out-Null
                            $env:DOCKER_CONFIG = $config
                            Set-Content -LiteralPath (Join-Path $config 'config.json') -Value '{"auths":{"https://index.docker.io/v1/":{}}}' -Encoding Ascii
                            # Jenkins sets the console input encoding to UTF-8 with a BOM.
                            [Console]::InputEncoding = [Text.UTF8Encoding]::new($false)
                            $env:DOCKERHUB_TOKEN | & $docker --host $env:DOCKER_HOST login --username $env:DOCKERHUB_USERNAME --password-stdin
                            if ($LASTEXITCODE -ne 0) { throw 'Docker Hub login failed.' }
                            foreach ($component in @(
                                @{prefix=''; artifact='target/dockerhub-image.txt'},
                                @{prefix='frontend-'; artifact='target/dockerhub-frontend-image.txt'}
                            )) {
                                $buildTag = "${repository}:$($component.prefix)$buildNumber"
                                $revisionTag = "${repository}:$($component.prefix)$revision"
                                & $docker --host $env:DOCKER_HOST tag $buildTag $revisionTag
                                if ($LASTEXITCODE -ne 0) { throw 'Could not create the Git revision image tag.' }
                                $localImageId = (& $docker --host $env:DOCKER_HOST image inspect --format '{{.Id}}' $buildTag).Trim()
                                if ($LASTEXITCODE -ne 0 -or -not $localImageId) { throw 'Could not inspect the locally built image.' }
                                & $docker --host $env:DOCKER_HOST push $buildTag
                                if ($LASTEXITCODE -ne 0) { throw 'Docker Hub build-number tag push failed.' }
                                & $docker --host $env:DOCKER_HOST push $revisionTag
                                if ($LASTEXITCODE -ne 0) { throw 'Docker Hub Git revision tag push failed.' }

                                & $docker --host $env:DOCKER_HOST pull $revisionTag
                                if ($LASTEXITCODE -ne 0) { throw 'Docker Hub Git revision tag pull failed.' }
                                $pulledImageId = & $docker --host $env:DOCKER_HOST image inspect --format '{{.Id}}' $revisionTag
                                if ($LASTEXITCODE -ne 0 -or $pulledImageId -ne $localImageId) {
                                    throw 'Pulled registry image does not match the locally built image.'
                                }
                                $repoDigests = & $docker --host $env:DOCKER_HOST image inspect --format '{{json .RepoDigests}}' $revisionTag
                                if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect the registry digest.' }
                                $digestPattern = '^(docker.io/)?' + [regex]::Escape($repository) + '@sha256:[a-f0-9]{64}$'
                                $registryRefs = @($repoDigests | ConvertFrom-Json | Where-Object { $_ -cmatch $digestPattern })
                                if ($registryRefs.Count -ne 1) { throw 'Expected a single digest for the pulled repository.' }
                                Set-Content -LiteralPath $component.artifact -Value $registryRefs[0] -Encoding Ascii
                                Write-Output ('Verified Docker Hub manifest digest: ' + $registryRefs[0])
                            }
                        } finally {
                            if ($safeConfigPath -and (Test-Path -LiteralPath $configPath)) {
                                $configFile = Join-Path $configPath 'config.json'
                                if (Test-Path -LiteralPath $configFile -PathType Leaf) {
                                    Remove-Item -LiteralPath $configFile -Force
                                }
                                [IO.Directory]::Delete($configPath)
                            }
                        }
                    ''')
                }
            }
        }

        stage('TEST AWS CREDENTIALS') {
            when { expression { params.DEPLOY_TO_EKS == true } }
            steps {
                powershell(script: '& ./ci/eks-infra.ps1 -Action VerifyAws')
            }
        }

        stage('SETUP TERRAFORM') {
            when { expression { params.DEPLOY_TO_EKS == true } }
            steps {
                powershell(script: '& ./ci/tests/eks-nodeport-plan.Tests.ps1')
                powershell(script: '& ./ci/eks-infra.ps1 -Action Terraform')
            }
        }

        stage('UPDATE KUBECONFIG') {
            when { expression { params.DEPLOY_TO_EKS == true } }
            steps {
                powershell(script: '& ./ci/eks-infra.ps1 -Action Kubeconfig')
            }
        }

        stage('DEPLOY TO AWS KUBERNETES') {
            when { expression { params.DEPLOY_TO_EKS == true } }
            steps {
                powershell(script: '& ./ci/eks-rollout.ps1')
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'target/*.jar, target/site/jacoco/**, target/dockerhub*-image.txt, target/foyer-public-url.txt', fingerprint: true
        }
        cleanup {
            script {
                def recipient = params.NOTIFICATION_EMAIL?.trim()
                if (recipient) {
                    if (recipient ==~ /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/) {
                        catchError(buildResult: 'SUCCESS', stageResult: 'SUCCESS', catchInterruptions: false,
                                   message: 'Could not send the build result email.') {
                            mail to: recipient,
                                 subject: "[Foyer] ${currentBuild.currentResult} - build #${env.BUILD_NUMBER}",
                                 body: "Job: ${env.JOB_NAME}\nResult: ${currentBuild.currentResult}\nBuild: ${env.BUILD_URL}"
                        }
                    } else {
                        echo 'NOTIFICATION_EMAIL must be one email address. Notification skipped.'
                    }
                }
            }
        }
    }
}
