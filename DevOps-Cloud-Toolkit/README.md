# DevOps Cloud Toolkit — CloudScope

A Java 17 cost-visibility dashboard plus cloud-operations utilities covering local cost reports, object-storage backups, GitHub Actions CI/CD, and Kubernetes deployment. The dashboard runs locally with clearly labeled sample data and never requires cloud credentials for the demo mode.

## What is included

- **Cloud cost dashboard:** responsive web UI served by a JDK-only Java 17 HTTP server (`com.sun.net.httpserver`), with sample data or a locally configured JSON cost export. No Node.js, Maven, or external services are required to run the dashboard.
- **Backup utility:** the JDK-only Java CLI creates a compressed `.tar.gz` archive and uploads it to Amazon S3 or Google Cloud Storage using the corresponding installed cloud CLI.
- **GitHub Actions CI/CD:** compiles the Java server and tools, runs the backup unit tests and HTTP smoke tests on pull requests, and publishes a versioned OCI image to GitHub Container Registry after changes land on `main`.
- **Automated cloud backups:** daily schedule and manual provider selection; short-lived AWS/GCP credentials are obtained with GitHub OIDC rather than stored service keys.
- **Kubernetes demo:** two-replica deployment and ClusterIP service with non-root execution, resource bounds, probes, dropped Linux capabilities, and read-only filesystem.
- **Dockerized web app:** multi-stage `eclipse-temurin:17` image, container health check, and local Compose setup.

## Run locally

Requirements: JDK 17 or newer. On Windows, run `start.bat`, or from any shell:

```powershell
java --add-modules jdk.httpserver src/main/java/CloudScopeServer.java
```

Open `http://localhost:8080` (set the `PORT` environment variable to use another port). The dashboard API responds at `/api/health` and `/api/costs?provider=mock&month=2025-03`.

To run the container with Docker (requires Docker; the image builds the Java server inside `eclipse-temurin:17`):

```powershell
docker compose up --build
```

The web container runs as UID 10001 with a read-only filesystem and no Linux capabilities.

## Cost reports

The dashboard supports two providers, selected with `COST_PROVIDER` or the `provider` query parameter:

- **`mock` (default):** built-in sample amounts, clearly marked `isSample: true` in the API response and "· sample" in the UI.
- **`file`:** reads a local JSON cost export from the path in `COST_REPORT_FILE`. Copy `data/cost-report.example.json` to a file of your choice and point the variable at it:

```powershell
$env:COST_PROVIDER = "file"
$env:COST_REPORT_FILE = ".\data\cost-report.json"
java --add-modules jdk.httpserver src/main/java/CloudScopeServer.java
```

The file may be a JSON object with a `services` array or a bare array. Each entry needs a name (`name`, `service`, `serviceName`, or `description`) and an amount (`amount`, `cost`, `total`, or `value`); an optional top-level `currency` field defaults to `USD`. Amounts are summed for `total` and sorted descending. See `data/cost-report.example.json`.

> The previous Node.js dashboard queried AWS Cost Explorer and BigQuery billing exports directly. That live cloud billing integration was removed in the Java migration because it depended on vendor SDKs; supply a billing export file (for example, downloaded from your cloud console or produced by a separate pipeline) via `COST_REPORT_FILE` instead. This dashboard does not call any cloud provider APIs.

Provider billing data can be delayed. Month boundaries use UTC. Figures are provider-specific usage charges and should not be treated as accounting values. This sample has no budgets, billing alerts, or chargeback controls.

## Backups

The backup utility needs only JDK 17+ and either the AWS CLI or Google Cloud CLI installed and authenticated. A dry run builds and validates the archive without contacting a provider:

```powershell
java --add-modules jdk.httpserver src/main/java/CloudBackup.java --dry-run
```

To upload a backup, select a provider, configure the source and bucket, and run the Java utility. The cloud CLI uses its normal local credential configuration:

```powershell
$env:BACKUP_PROVIDER = "aws"
$env:BACKUP_SOURCE_DIR = ".\data"
$env:BACKUP_PREFIX = "nightly"
$env:AWS_REGION = "us-east-1"
$env:AWS_S3_BUCKET = "your-private-backup-bucket"
java --add-modules jdk.httpserver src/main/java/CloudBackup.java
```

For Google Cloud Storage, set `BACKUP_PROVIDER=gcp` and `GCS_BUCKET`, authenticate `gcloud`, and run the same command. Backups are uploaded as `tar.gz`; S3 uploads request AES-256 server-side encryption. The tool excludes Git metadata, build/dependency output, `.env` files, Google service config, local SDK config, and common key/certificate files. Review your source directory and bucket retention/encryption policy before using production data. The temporary archive is removed after upload.

Without the appropriate bucket, cloud CLI, and cloud credentials, the utility reports an error; it does not simulate an upload.

### Scheduled GitHub backups

The workflow at `.github/workflows/cloud-backup.yml` can be run manually with AWS or GCP, or daily at 02:15 UTC when the provider's OIDC configuration is present. Add these **repository variables** (not service-account JSON secrets):

| AWS variable | Purpose |
|---|---|
| `AWS_BACKUP_ROLE_ARN` | IAM role trusted for this GitHub repository's OIDC subject |
| `AWS_REGION` | Backup bucket region |
| `AWS_BACKUP_BUCKET` | Private S3 destination bucket |
| `BACKUP_PREFIX` | Optional object-key prefix |

| GCP variable | Purpose |
|---|---|
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | Full Workload Identity Provider resource name |
| `GCP_BACKUP_SERVICE_ACCOUNT` | Service account to impersonate |
| `GCP_PROJECT_ID` | GCP project ID |
| `GCP_BACKUP_BUCKET` | Private Cloud Storage destination |
| `BACKUP_PREFIX` | Optional object-key prefix |

Configure each cloud trust policy to restrict the GitHub OIDC subject to this repository and the intended branch/environment. Grant only object creation in the destination prefix; avoid broad bucket administration and long-lived keys. A scheduled run skips a provider that has no OIDC identifier configured; manually selecting an unconfigured provider fails rather than silently succeeding.

The example workflow backs up the checked-out repository contents, not a database or live application volume. Adapt `BACKUP_SOURCE_DIR` and its exclusions before backing up production data. Set bucket lifecycle/retention policies independently.

## GitHub Actions image pipeline

`.github/workflows/devops-cloud-toolkit.yml` compiles the Java server and backup tools with JDK 17 and runs the Java backup and dashboard HTTP smoke tests for pull requests and pushes. Successful `main` pushes build and publish:

```text
ghcr.io/gem-rgb/java-projects/devops-cloud-toolkit:latest
ghcr.io/gem-rgb/java-projects/devops-cloud-toolkit:sha-<commit>
```

The workflow uses the repository-provided `GITHUB_TOKEN` with package-write permission. Set the published package to public for unauthenticated cluster pulls, or configure an image pull secret in your cluster.

## Kubernetes

Configure the image and the non-secret `COST_PROVIDER`/`COST_REPORT_FILE` values in `k8s/configmap.yaml`, then:

```powershell
kubectl apply -k k8s
kubectl port-forward service/cloud-dashboard 8080:80
```

Open `http://localhost:8080`. The default ConfigMap uses sample data. To serve a local cost export in the cluster, mount the JSON file into the pod and set `COST_REPORT_FILE` to its path; the sample pod disables automatic service-account token mounting. Do not mount static cloud keys into the container.

## Project layout

```text
src/main/java/CloudScopeServer.java   Java 17 dashboard server (JDK-only)
src/main/java/CloudBackup.java        Java tar.gz and cloud CLI backup utility
src/main/java/HealthCheck.java        Container health-check helper
public/                               Static frontend (index.html, styles.css, app.js)
data/cost-report.example.json         Example local cost export for COST_PROVIDER=file
test/CloudBackupTest.java             Archive and exclusion tests
test/CloudScopeSmokeTest.java         Dashboard HTTP smoke tests
k8s/                                  Kubernetes manifests
Dockerfile, compose.yaml              Container image and local compose setup
```

## Operational boundaries

- This demo reads cost data; it does not provision infrastructure, enforce budgets, or change cloud resources.
- The dashboard has no live AWS/GCP billing integration; use `COST_REPORT_FILE` with an export you produce separately.
- The backup tool requires local temporary disk space, a supported cloud CLI, configured bucket credentials, and appropriate storage permissions; storage durability and retention are governed by the destination bucket.
- The GitHub Actions examples require repository permissions, OIDC trust setup, and cloud bucket configuration before cloud jobs can upload anything.
