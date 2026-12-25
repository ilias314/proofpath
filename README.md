# Proofpath

A local career engine for computer science students: compare internship postings with
what you can prove, then close the gaps. See [docs/PRD.md](docs/PRD.md).

**Status:** milestone 2. Paste a posting, have its requirements extracted, correct them, set
your skill levels and see a readiness score and the gaps across your target postings.
Onboarding, daily plans and skill proof are not built yet.

## Run

Needs Docker.

```sh
cp .env.example .env      # then set POSTGRES_PASSWORD
docker compose up --build
```

Open <http://localhost:8420>.

AI analysis is free. It runs on your computer with [Ollama](https://ollama.com):

```sh
ollama pull qwen2.5-coder:7b
```

Keep Ollama running while you use the app. The model needs about 6 GB of graphics memory, or
it runs more slowly on the processor. To use another model, set `OLLAMA_MODEL` in `.env`.

The paid Claude API is optional: set `AI_PROVIDER=anthropic` and `ANTHROPIC_API_KEY` in `.env`.
Those calls are logged with their cost and refused above the monthly cap in Settings.

The app has no accounts. It listens on localhost only, and anyone using your computer
session can open it.

## Develop

Needs Java 25, Node 26 and Docker.

```sh
docker compose up -d db
cd backend && ./mvnw spring-boot:run      # API on 127.0.0.1:8420
cd frontend && npm ci && npm run dev      # UI on 127.0.0.1:5173, proxies /api
```

## Evaluate extraction quality

See [eval/README.md](eval/README.md).

## Test

```sh
cd backend && ./mvnw verify               # uses Testcontainers, so Docker must be running
cd frontend && npm run typecheck && npm run lint && npm test
```
