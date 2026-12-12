# DevOps Delivery Pipeline on AWS EKS

I designed and built this delivery pipeline end to end, from automated testing and artifact publication to AWS EKS deployment, rollout verification, and monitoring. A small Java service serves as the deployment target.

## Pipeline implementation

- Built the [Jenkins pipeline](Jenkinsfile) for Maven builds, Mockito and MySQL integration tests, JaCoCo coverage, SonarQube analysis, Nexus artifact publication, and Docker Hub image delivery. Commits [457968f](https://github.com/Aminebht/devops-delivery-pipeline/commit/457968f82bcf7da521761c4d4eccc803e098865b) and [9ceee4c](https://github.com/Aminebht/devops-delivery-pipeline/commit/9ceee4c39fad1aecc79cb337282f99b516e9ce6e).
- Defined the [Amazon EKS infrastructure](terraform) in Terraform. Wrote the [rollout script](ci/eks-rollout.ps1) to deploy by image digest, wait for Kubernetes workloads, and check the API after deployment. Commits [f1c623f](https://github.com/Aminebht/devops-delivery-pipeline/commit/f1c623f5d13f8be5d5ddce586a09a9ac6a32bab4) and [478c846](https://github.com/Aminebht/devops-delivery-pipeline/commit/478c846fef7dbeab3e5cf0de7d03dfb9cbaeff89).
- Added [Prometheus scraping and a Grafana dashboard](k8s/monitoring) for metrics exposed by Spring Boot Actuator. Commit [6227fe5](https://github.com/Aminebht/devops-delivery-pipeline/commit/6227fe55d8b1ae9267ba9a184c55649ea21e87b8).

## Run the local demo

Use Docker with Linux containers and the Compose plugin. From a fresh clone:

```sh
docker compose up --build --wait
docker compose exec -T api sh /app/smoke.sh
docker compose down
```

The first command builds and starts the API and MySQL. The smoke check verifies application health, an API read backed by MySQL, and Prometheus-format JVM metrics. The demo uses local-only database settings and listens on `127.0.0.1:8082`. Docker needs access to the public container registries and Maven dependencies on the first build. AWS, Jenkins, Nexus, and SonarQube credentials are unnecessary.

See the [local demo guide](docs/local-demo.md) for expected output and troubleshooting. See the [EKS pipeline walkthrough](docs/eks-pipeline.md) for the cloud stages and their verification steps.
