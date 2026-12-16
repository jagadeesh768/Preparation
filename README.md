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

### Local Docker Compose CD

The pipeline polls `main` every five minutes and runs CI on each detected change.
After CI succeeds, it deploys the production Compose stack to this PC when
`LOCAL_CD_ENABLED=true` is set in Jenkins' global environment variables. The local
deployment is served at <http://localhost:8082>; it uses separate Docker volumes and
does not replace the existing development app on ports 5173 and 8080.

The Jenkins Windows service must be able to run `docker` and access the Docker
Engine. Add these Jenkins **Secret text** credentials under **Manage Jenkins →
Credentials → System → Global credentials**:

- `instrument-guide-openai-api-key`
- `instrument-guide-postgres-password`
- `instrument-guide-mongodb-root-password`
- `instrument-guide-mongodb-app-password`

Use your OpenAI API key for the first credential. Generate long random hexadecimal
values for the three database password credentials (for example, with
`openssl rand -hex 32`). Never paste secrets into the Jenkinsfile or commit them.
The deployment uses `.env.production.example` only for non-secret defaults; the
secret values are injected from Jenkins credentials at runtime.

In **Manage Jenkins → System → Global properties → Environment variables**, set
`LOCAL_CD_ENABLED` to `true`. Then trigger **Build Now** on the
`Instrument-Guide-CI` job. If CI passes and the Jenkins service account can access
Docker, the app will be available at <http://localhost:8082>. Subsequent pushes to
`main` are detected by polling and deployed after their CI stages pass. The PC,
Jenkins service, and Docker Engine must remain running for builds and deployments.
