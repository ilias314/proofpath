# Proofpath

A local career engine for computer science students: compare internship postings with
what you can prove, then close the gaps. See [docs/PRD.md](docs/PRD.md).

**Status:** milestone 1 (project skeleton). The app starts, shows the navigation and both
themes, and reads the AI spend cap from the database. It does not analyse postings yet.

## Run

Needs Docker.

```sh
cp .env.example .env      # then set POSTGRES_PASSWORD
docker compose up --build
```

Open <http://localhost:8420>.

The app has no accounts. It listens on localhost only, and anyone using your computer
session can open it.

## Develop

Needs Java 25, Node 26 and Docker.

```sh
docker compose up -d db
cd backend && ./mvnw spring-boot:run      # API on 127.0.0.1:8420
cd frontend && npm ci && npm run dev      # UI on 127.0.0.1:5173, proxies /api
```

## Test

```sh
cd backend && ./mvnw verify               # uses Testcontainers, so Docker must be running
cd frontend && npm run typecheck && npm run lint && npm test
```
