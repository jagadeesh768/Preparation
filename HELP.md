# Instrument Guide

Instrument Guide is a Java 21 / Spring Boot 3.4 application with Spring AI, OpenAI,
PostgreSQL/pgvector for RAG, MongoDB for device catalog and conversation history, a
Spring Cloud Gateway, and a React/Vite frontend.

## Run locally with Docker Compose

Prerequisites: Docker Compose and an OpenAI API key. For running the UI outside
Compose, use Node.js 22.12 or newer.

The app uses the supplied local MongoDB server and the `instrument_guide` database.
MongoDB creates the database and collections on the first write. The app seeds common
device choices only when its `instrument_devices` collection is empty.

For Docker Compose, set the OpenAI key and run:

```powershell
$env:OPENAI_API_KEY = "your-key"
docker compose up --build
```

Compose connects to MongoDB on the Windows host through `host.docker.internal`. For
running the backend directly on Windows instead, set
`$env:MONGODB_URI = "mongodb://localhost:27017/instrument_guide"`.

Open the UI at <http://localhost:5173>. The API Gateway listens on port 8080 and
PostgreSQL is exposed on port 5432. The frontend proxies `/api` requests through the
Gateway. Do not commit API keys or put them in frontend environment variables.

The answer endpoint is `POST /api/v1/ai/answers`. Its request body is:

```json
{
  "conversationId": "c8ad552e-719c-4813-9df5-34f0ab2d3d44",
  "device": "Oscilloscope",
  "question": "How do I measure a 1 kHz signal safely?"
}
```

It streams Server-Sent Events named `sources`, `delta`, `done`, or `error`.
Upload a PDF datasheet as multipart form field `file` to
`POST /api/v1/datasheets`; an optional `device` form field can label its chunks.
The device explorer loads from `GET /api/v1/devices`; the UI falls back to its built-in
choices if the catalog service is unavailable. Successful user and assistant turns are
stored in MongoDB. The UI restores a conversation with
`GET /api/v1/history/{conversationId}`.

## Run checks without Docker

The backend tests and package build can run from PowerShell:

```powershell
.\gradlew.bat test bootJar
```

Build the frontend:

```powershell
Set-Location frontend
npm install
npm run build
```

For local development without Compose, start PostgreSQL with pgvector and MongoDB.
Set `OPENAI_API_KEY` and `MONGODB_URI`; then run `.\gradlew.bat bootRun`, start the
Gateway in `api-gateway`, and run the frontend with `npm run dev`. The Vite proxy
defaults to `http://localhost:8080`; override it with `VITE_API_PROXY_TARGET` if needed.

## Deployment notes

This starter does not yet provide authentication/authorization. A conversation UUID
currently acts as a bearer identifier for its history, so add user-bound authorization
before exposing the API publicly. Admin-only upload permissions and malware scanning
are also not implemented. The LLM must not be used as a safety interlock or as the sole
authority for hazardous work.
