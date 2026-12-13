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
- `gradlew` / `gradlew.bat` — Gradle wrapper

The Java package namespace is currently `com.example.demo`; the Gateway package is
`com.example.gateway`.

## Jenkins

The root `Jenkinsfile` runs backend tests and packaging, builds the Gateway, and runs
`npm ci` plus the frontend production build. Create a Pipeline job using "Pipeline
script from SCM", select Git, set the repository URL and `main` branch, and use
`Jenkinsfile` as the script path. The Windows Jenkins agent needs Java 21 and Node.js
available to its service account. These build stages do not need an OpenAI API key;
keep API keys in Jenkins Credentials for deployment jobs rather than in Git.
