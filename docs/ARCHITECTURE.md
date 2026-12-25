# Proofpath: Architecture

## 1. Shape

A **modular monolith**: one Spring Boot application, one React single-page app served by it, one PostgreSQL database. No microservices, message broker or cache server: a single local user does not need them.

```mermaid
flowchart LR
    B["Browser: React app"] -->|"REST + JSON, localhost"| API
    subgraph APP["Spring Boot application"]
        API["REST controllers"] --> SVC["Domain services"]
        SVC --> REPO["JPA repositories"]
        SVC --> LLM["LlmClient port"]
        SVC --> GH["GitHub client"]
        SVC --> DOC["Document renderer"]
        JOBS["Background job runner"] --> SVC
    end
    REPO --> DB[("PostgreSQL")]
    LLM --> CA["Claude API: models, web search, web fetch"]
    GH --> GHA["GitHub REST API"]
```

## 2. Stack and reasons

| Area | Choice | Reason and trade-off |
|---|---|---|
| Language | Java 25 LTS | Current long-term release |
| Framework | Spring Boot 4.x | What target employers use; heavier than Node |
| Persistence | Spring Data JPA, Hibernate, Flyway | Standard; watch for N+1 queries |
| Database | PostgreSQL in Docker | Realistic for backend work; requires Docker |
| Build | Maven | Common in German Java teams |
| AI | `com.anthropic:anthropic-java` behind our own interface | Official SDK; the interface allows Ollama later |
| Documents | Apache POI (Word), OpenHTMLtoPDF (PDF) | Two renderers from one document model; confirm both in a spike in milestone 7 |
| Frontend | React, TypeScript (strict), Vite | As briefed |
| Styling | Tailwind CSS, shadcn/ui | Accessible components we own |
| Server state | TanStack Query | Replaces most of the need for Zustand: almost all state here lives on the server. Add Zustand only if real client-only state appears |
| Validation (UI) | Zod | Checks forms and API responses |
| Charts | None in v1 | Progress bars are enough; add Recharts when a chart answers a question |

Versions were pinned in milestone 1: `backend/pom.xml` (Spring Boot 4.2.1, which manages the library versions), `frontend/package.json` with its lock file, and the image tags in `Dockerfile` and `compose.yaml` (PostgreSQL 18.7). TypeScript stays on 6.0 until typescript-eslint supports 7. shadcn/ui is added with the first component that needs it.

Default ports are 8420 for the app and 5440 for PostgreSQL, both on `127.0.0.1`.

## 3. Backend modules

Package by feature. A module exposes a service; other modules do not use its repositories.

| Module | Responsibility |
|---|---|
| `profile` | Profile, experience, CV upload, interview |
| `catalog` | Skills, prerequisites, study task templates |
| `posting` | Postings, requirements, unknown terms |
| `readiness` | Skill levels, gaps, score (pure logic) |
| `plan` | 60-day plan, daily plan, log |
| `proof` | Quizzes, repository reviews, evidence |
| `search` | Job search and job reports |
| `application` | Application tracker |
| `document` | CV and cover letter generation and export |
| `ai` | `LlmClient`, prompts, schemas, cost log, cap, jobs |
| `data` | Export, import, deletion |

Rules:
- Controllers validate input and call one service. No business logic in them.
- API uses DTOs (Java records); entities never leave the service layer.
- Constructor injection only.
- `readiness` and daily plan selection are pure Java, with no I/O and no AI, so they are fully testable.
- Only `ai` imports the provider SDK.
- **AI output is a proposal.** It is parsed, validated against domain rules, then saved by a service. The model never touches the database.

## 4. Long-running work

Search and code review can take minutes. The request creates an `ai_job` row and returns its id; a bounded executor runs it; the UI polls the status. Jobs found running after a restart are marked failed and can be retried. No database transaction stays open during an external call: read, call, then write in a short transaction.

## 5. Errors

Errors are returned as RFC 9457 problem details from one `@RestControllerAdvice`, with a stable `code` the UI can act on (`AI_KEY_MISSING`, `AI_BUDGET_REACHED`, `AI_REFUSED`, `GITHUB_RATE_LIMITED`, `VALIDATION_FAILED`).

## 6. Security and privacy

### Threats and controls

| Threat | Control |
|---|---|
| Other devices on the network reach the app | App and database bind to `127.0.0.1` only |
| A website in the same browser calls the local API | CSRF tokens, `Origin` and `Host` checks, no CORS in production |
| API key leaks | Read from an untracked `.env`; never stored in the database, logs, exports or sent to the browser |
| Injected instructions in postings or repository files | Treated as data in clearly marked blocks; flows that read them get no tools that change anything; output must match a schema; level changes need the rules in §7 of the PRD |
| Malicious repository content | Code is read, never run; size and file-count limits; binary and secret-like files skipped |
| Server-side request forgery through links | Any link the app itself opens must be `http(s)` to a public address |
| Harmful upload | CV limited to PDF or DOCX, size limit, type checked by content |
| Script injection in shown text | React escaping, no raw HTML from AI or postings, strict Content Security Policy |
| Personal data in logs | Log ids, sizes and costs, not content |

Spring Security provides headers and CSRF protection. There are no accounts in v1: anyone with access to the computer's user session can open the app. This is stated in the README. Hosting the app would require authentication first.

Disk encryption is left to the operating system; database contents are not separately encrypted.

### What leaves the machine

| Step | Sent to the AI provider |
|---|---|
| Onboarding | CV, repository names and summaries, interview answers |
| Posting analysis | Posting text and skill catalog |
| Job search | Role, location, start date and skill names. **Never the CV** |
| Quiz | Skill definition and answers |
| Code review | Selected repository files and answers |
| Documents | Profile facts and posting |

The app shows this the first time each step runs. The provider's API data retention terms must be checked and linked before release.

Contact details (name, address, phone, email, photo) are added to documents **locally** by the renderer and are not included in document prompts. Uploading the CV during onboarding does send whatever the file contains; the upload screen says so.

### Data ownership
- **Export:** one ZIP with versioned JSON plus uploaded and generated files. Also CSV for applications and Markdown for the profile.
- **Import:** into an empty installation, validated by format version.
- **Delete:** removes all personal data and files; the skill catalog remains.
- **Backup:** the export, or `pg_dump` for developers.
- **OAuth tokens:** none in v1. Google integration will need its own design.

## 7. Repository layout

```text
proofpath/
├─ docs/
├─ backend/
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/<base package>/{profile,catalog,posting,readiness,plan,
│     │                             proof,search,application,document,ai,data,common}
│     ├─ main/resources/{db/migration,catalog,prompts}
│     └─ test/
├─ frontend/
│  └─ src/{app,features/<feature>,components/ui,lib,styles}
├─ eval/            labelled postings and repositories
├─ compose.yaml
├─ .env.example
└─ README.md
```

The skill catalog is a versioned YAML file loaded into the database, so changes are reviewed like code. User edits are stored separately and survive updates.

## 8. Running it

- **Use:** `docker compose up` starts PostgreSQL and the app, which serves the built frontend on one localhost port.
- **Develop:** Compose runs PostgreSQL; backend and Vite run directly, with Vite proxying `/api`.

## 9. Testing

| Level | Tool | Covers |
|---|---|---|
| Unit | JUnit 5, AssertJ | Score, gap priority, plan rules, cost cap, mapping validation |
| Integration | Spring Boot Test, Testcontainers (PostgreSQL) | Repositories, migrations, API, transactions |
| External APIs | WireMock | AI and GitHub success, refusal, truncation, rate limit, bad JSON |
| Frontend | Vitest, Testing Library | Forms, states, key components |
| End to end | Playwright | Journeys J2, J4 and J6 with a fake AI provider |
| AI quality | Scripts over `eval/` | Real calls, run by hand because they cost money |

Automated tests never call the paid API. CI runs type checks, linting, unit, integration and frontend tests on every push.
