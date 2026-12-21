# Jenkins CI/CD Pipeline: Java, SonarQube, Trivy, Argo CD and Kubernetes

[![CI](https://github.com/Saphona/Improved-cicd/actions/workflows/ci.yml/badge.svg)](https://github.com/Saphona/Improved-cicd/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![Jenkins](https://img.shields.io/badge/Jenkins-pipeline-D24939)
![Argo CD](https://img.shields.io/badge/GitOps-Argo%20CD-EF7B4D)

A Spring Boot application delivered by a full pipeline: every push is built, tested, quality-gated,
containerised, security-scanned and deployed to Kubernetes through GitOps. A failing test, a failed
SonarQube quality gate or a critical CVE stops the release.

<img width="1774" height="887" alt="Architecture" src="https://github.com/user-attachments/assets/8b1faa46-6a6b-4773-8229-abb4e7c8af9f" />

## Pipeline flow

```mermaid
flowchart LR
  Dev[Developer push] --> GH[GitHub]
  GH -- webhook --> J[Jenkins]
  J --> B[Build + unit tests + JaCoCo]
  B --> S[SonarQube analysis]
  S --> Q{Quality gate}
  Q -- pass --> D[Docker build]
  D --> T{Trivy scan}
  T -- pass --> R[Push to Docker Hub]
  R --> M["Bump image tag in manifests<br/>(commit tagged [skip ci])"]
  M --> GH
  GH -- watches manifests --> A[Argo CD]
  A --> K[Kubernetes]
```

| Stage | What it does | Fails the build when |
|---|---|---|
| Build and Test | `mvn verify`, JUnit 5 tests, JaCoCo coverage | compilation error or failing test |
| Static Code Analysis | SonarQube scan with coverage | n/a (feeds the gate) |
| Quality Gate | waits for the SonarQube verdict | gate status is not OK |
| Build Image | multi-stage Dockerfile, non-root runtime | build error |
| Image Scan | Trivy: reports HIGH, blocks fixable CRITICAL | critical CVE with a fix available |
| Push Image | tag `<build>-<git sha>` to Docker Hub | registry error |
| Update Manifest | commits the new tag; Argo CD syncs it | push rejected |

## Repository layout

```
spring-boot-app/            Application, Dockerfile, JenkinsFile
spring-boot-app-manifests/  Kubernetes manifests watched by Argo CD
  optional/                 Ingress and HPA, not synced unless moved up one level
argocd/application.yml      Argo CD Application definition
.github/workflows/ci.yml    Parallel GitHub Actions CI (build, test, scan)
docs/troubleshooting.md     Problems hit while building this, and the fixes
```

## Run it locally

```bash
cd spring-boot-app
mvn verify                      # build + tests (Java 17)
java -jar target/spring-boot-web.jar
# http://localhost:8080          app
# http://localhost:8080/actuator/health
```

```bash
docker build -t spring-boot-app:local spring-boot-app
docker run --rm -p 8080:8080 spring-boot-app:local
```

## Jenkins setup

1. **Plugins:** Docker Pipeline, SonarQube Scanner, Git, Pipeline.
2. **Credentials** (Manage Jenkins > Credentials):
   - `docker-cred`: Docker Hub username and access token
   - `github`: GitHub personal access token (secret text) with write access to this repo
3. **SonarQube:** Manage Jenkins > System > SonarQube servers: add a server named `sonarqube`
   with its URL and token. In SonarQube, add a webhook to `http://<jenkins>:8080/sonarqube-webhook/`
   (required for the quality gate step).
4. **Job:** Pipeline from SCM, script path `spring-boot-app/JenkinsFile`, GitHub webhook trigger.

## Argo CD setup

```bash
kubectl apply -f argocd/application.yml
```

Argo CD then keeps the `spring-boot-app` namespace in sync with `spring-boot-app-manifests/`.

## Design decisions

- **GitOps instead of `kubectl apply` from Jenkins.** Jenkins never needs cluster credentials. Git is
  the audit trail and a rollback is a `git revert`.
- **`[skip ci]` on the manifest commit.** The pipeline pushes to the same repo it builds from; without
  this it would trigger itself forever.
- **Quality gate and Trivy block the release.** Checks that only report are easy to ignore.
- **Image tag = build number + commit SHA.** Every running image is traceable to a commit.
- **Docker socket on the build agent.** Simple and fast, but it gives the build full control of the
  host's Docker daemon. Acceptable for a lab; for shared Jenkins use Kaniko or Buildah instead.
- **Pinned, vetted tool versions.** Trivy's own release and GitHub Action tags were compromised in
  March 2026 (CVE-2026-33634). Both pipelines run a vendor-listed safe Trivy image by explicit
  version instead of `latest` or a mutable action tag. Next step: pin by image digest / commit SHA.
- **Hardened workload.** Non-root user, read-only root filesystem, dropped capabilities, resource
  limits, readiness/liveness probes, rolling update with zero unavailable pods.

## Roadmap

- [ ] Terraform for the EC2 hosts (Jenkins, SonarQube) and Jenkins Configuration as Code
- [ ] Prometheus + Grafana dashboard using `/actuator/prometheus`
- [ ] Separate repo for manifests; Helm or Kustomize with dev/prod overlays
- [ ] Slack notifications and DORA metrics
- [ ] Upgrade to Spring Boot 4.x

## Troubleshooting

See [docs/troubleshooting.md](docs/troubleshooting.md) for the issues I hit (Jenkins/Java
compatibility, SonarQube setup, kind port conflicts, Argo CD operator) and how I fixed them.

## Credits

The sample application and the original pipeline layout are based on
[Abhishek Veeramalla's Jenkins-Zero-To-Hero](https://github.com/iam-veeramalla/Jenkins-Zero-To-Hero)
course. Pipeline hardening, tests, container/Kubernetes hardening and documentation are my additions.
