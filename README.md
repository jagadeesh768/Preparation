# Instrument Guide

A sample project for electronics, Instrument Guide is a full-stack application for
technical information and guidance about electrical and electronics instruments. It
includes a Java 21 / Spring Boot AI service, a Spring Cloud API Gateway, a React/Vite
frontend, MongoDB catalog and history storage, and PostgreSQL with pgvector for
datasheet retrieval.

## Requirements

- Java 21
- Docker Desktop with Docker Compose
- MongoDB listening on the host at port 27017
- An OpenAI API key with API billing/credits available
- Node.js 22 or newer only when running the frontend outside Docker

## Run from a clone

```powershell
git clone <repository-url>
Set-Location <cloned-project-folder>
Copy-Item .env.example .env
```

Edit `.env` and set `OPENAI_API_KEY`. Keep `.env` private; it is ignored by Git.
Start MongoDB locally, then start the application services:

```powershell
docker compose up --build
```

Compose starts PostgreSQL/pgvector, the AI service, API Gateway, and frontend. It
connects to MongoDB on the Windows host through `host.docker.internal`.

- UI: <http://localhost:5173>
- API Gateway: <http://localhost:8080>
- AI service: <http://localhost:8081>
- PostgreSQL: `localhost:5432`
- MongoDB: `localhost:27017`

Stop the Compose services with `docker compose down`. The PostgreSQL data volume is
preserved unless explicitly removed.

## Build and test without Compose

From the project root:

```powershell
.\gradlew.bat --no-daemon test bootJar
.\gradlew.bat -p api-gateway --no-daemon build
Set-Location frontend
npm ci
npm run build
```

For native Windows backend runs, set the local MongoDB URI in the shell and use the
canonical timezone accepted by PostgreSQL:

```powershell
$env:MONGODB_URI = "mongodb://localhost:27017/instrument_guide"
$env:JAVA_TOOL_OPTIONS = "-Duser.timezone=Asia/Kolkata"
```

Run the backend with `.\gradlew.bat bootRun` from the root, and the Gateway with
`.\gradlew.bat -p api-gateway bootRun` from the root. Run the frontend with
`npm run dev` from `frontend`. Start all three processes in separate terminals.

## Project layout

- `src/` — Spring Boot AI, catalog, history, and datasheet APIs
- `api-gateway/` — Spring Cloud Gateway
- `frontend/` — React/Vite UI
- `compose.yaml` — local infrastructure and application services
- `compose.production.yaml` — production Docker Compose stack for a Linux VM
- `gradlew` / `gradlew.bat` — Gradle wrapper

The Java package namespace is currently `com.example.demo`; the Gateway package is
`com.example.gateway`.

## Jenkins

The root `Jenkinsfile` polls the configured `main` branch every five minutes, runs
backend tests and packaging, builds the Gateway, and runs the frontend production
build. Create a Pipeline job using "Pipeline script from SCM", select Git, set the
repository URL and `main` branch, and use `Jenkinsfile` as the script path. The
Windows Jenkins agent needs Java 21, Node.js, and the OpenSSH client available to its
service account.

### Oracle Cloud VM deployment

The pipeline deploys automatically after a successful build when `ORACLE_VM_HOST`
is configured in Jenkins. If it is absent, the deploy stage is skipped. It uses two
Jenkins credentials:

- `oracle-vm-ssh-key`: **SSH Username with private key** for the VM login.
- `oracle-vm-known-hosts`: **Secret file** containing the verified VM host key in
  OpenSSH `known_hosts` format.

Set `ORACLE_VM_HOST` to the VM's public IP or DNS name in Jenkins' global
environment variables. The SSH username is stored in the `oracle-vm-ssh-key`
credential (for example, `ubuntu`). Keep the VM's SSH port restricted to your own
address in the Oracle Cloud network rules. Do not disable SSH host-key checking.

To prepare `oracle-vm-known-hosts`, run `ssh-keyscan -H <VM-public-IP>` from a
trusted machine and verify its fingerprint against the VM's console before saving
the result as a Jenkins **Secret file** credential. This lets SSH reject unexpected
server keys.

In **Manage Jenkins → Credentials → System → Global credentials**, add the SSH
private key and known-hosts file using the exact IDs above. In **Manage Jenkins →
System → Global properties → Environment variables**, set `ORACLE_VM_HOST`.

Create an Ubuntu VM with at least 4 GB of memory (6 GB recommended; free-tier VM
capacity depends on your Oracle region). In the VM's VCN/security list, allow
inbound TCP 80 from the internet and TCP 22 only from your own public IP. Then
install Docker Compose and Git:

```bash
sudo apt update
sudo apt install -y docker.io docker-compose-v2 git
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER"
```

Reconnect over SSH so the Docker group change takes effect, then prepare the
deployment directory and environment file:

```bash
git clone --branch main https://github.com/jagadeesh768/Preparation.git ~/instrument-guide
cd ~/instrument-guide
cp .env.production.example .env
chmod 600 .env
```

Edit `.env` on the VM. Set a valid OpenAI API key and replace all three password
values with long random hexadecimal values (for example, generate each with
`openssl rand -hex 32`). Do not copy `.env` into Git or Jenkins logs. The example
file is only a template.

Add inbound TCP port 80 to the Oracle Cloud network rules for the VM. For the first
deployment, start the stack manually from `~/instrument-guide`:

```bash
docker compose --env-file .env -f compose.production.yaml up -d --build
```

The UI will then be available at `http://<VM-public-IP>/`. The production stack
serves the React build with Nginx, routes `/api/` requests to the Gateway, and keeps
PostgreSQL and MongoDB off the public network. Database volumes persist across
deployments. The Jenkins deploy stage subsequently pulls the latest `main` commit
and rebuilds/restarts the stack. For HTTPS, configure a domain and TLS reverse proxy
before sharing the site publicly.
