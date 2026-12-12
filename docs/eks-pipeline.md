# EKS pipeline walkthrough

A GitHub push can start the [Jenkins pipeline](../Jenkinsfile). The local demo exercises service startup and smoke checks. A Jenkins deployment additionally runs the steps below.

| Stage | What it does | What to inspect |
| --- | --- | --- |
| Build and test | A Windows Jenkins agent builds the frontend and runs `mvnw.cmd verify` against a separate MySQL test database. | JUnit results and the archived JaCoCo report |
| Quality and artifacts | SonarQube must pass its quality gate before Maven publishes the artifact to Nexus. | Quality-gate result and the Maven artifact version |
| Image delivery | Jenkins builds backend and frontend images and, when a Docker Hub repository is configured, publishes them and records verified digests. | Archived digest files |
| Infrastructure | With `DEPLOY_TO_EKS` enabled, [the infrastructure script](../ci/eks-infra.ps1) reviews the Terraform plan before provisioning or reusing the EKS environment. | Terraform plan and the cluster and worker status |
| Rollout and verification | [The rollout script](../ci/eks-rollout.ps1) deploys the recorded image digests, waits for Kubernetes rollouts, and checks the public frontend, API, and Swagger endpoint. | Deployment status and smoke-check results |
| Monitoring | The [monitoring manifests](../k8s/monitoring) configure Prometheus to scrape Spring Boot Actuator and provision a Grafana dashboard. Monitoring can be applied to the namespace separately. | Prometheus target health and the dashboard |

## Jenkins and AWS setup

Configure the job as **Pipeline script from SCM** or a multibranch pipeline so it builds the selected revision from this repository. Use a Windows agent labeled `foyer-windows` with the `foyer-jdk17` tool, Node.js, Docker, a MySQL test database, SonarQube, and Nexus. Configure the Jenkins credential IDs referenced by the pipeline. Docker Hub publishing is optional. The EKS deployment stage also needs an AWS profile, Terraform inputs, and the cluster permissions described in the [Terraform notes](../terraform/README.md).

The repository's EKS configuration was built for an AWS Learner Lab. Its HTTP NodePort demo uses test data, and its MySQL storage is tied to the worker node.
