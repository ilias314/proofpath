# Proofpath: Database

PostgreSQL, schema changes only through Flyway. One installation belongs to one person, so there is no user id on tables; hosting would require adding one.

Conventions: `uuid` primary keys, `timestamptz` in UTC, `date` for calendar days, enums stored as text with `CHECK` constraints, `version` column for optimistic locking on user-edited rows.

## 1. Relationships

```mermaid
erDiagram
    PROFILE ||--o{ EXPERIENCE : has
    PROFILE ||--o{ UPLOADED_FILE : has
    PROFILE ||--o{ INTERVIEW_SESSION : has
    INTERVIEW_SESSION ||--o{ INTERVIEW_TURN : contains

    SKILL ||--o{ SKILL_ALIAS : "known as"
    SKILL ||--o{ SKILL_PREREQUISITE : requires
    SKILL ||--o{ STUDY_TASK_TEMPLATE : has
    SKILL ||--o{ SKILL_EVIDENCE : "proven by"

    POSTING ||--o{ REQUIREMENT : lists
    REQUIREMENT }o--o| SKILL : "maps to"
    POSTING ||--o| APPLICATION : "tracked as"
    POSTING ||--o{ GENERATED_DOCUMENT : "tailored for"

    LEARNING_PLAN ||--o{ DAILY_PLAN : contains
    DAILY_PLAN ||--o{ PLAN_TASK : contains
    DAILY_PLAN ||--o| DAILY_LOG : "logged by"
    PLAN_TASK }o--|| SKILL : trains

    SKILL ||--o{ QUIZ_ATTEMPT : "tested in"
    QUIZ_ATTEMPT ||--o{ QUIZ_QUESTION : contains
    REPOSITORY ||--o{ CODE_REVIEW : "reviewed in"
    CODE_REVIEW }o--|| SKILL : assesses
    CODE_REVIEW ||--o{ REVIEW_QUESTION : asks

    QUIZ_ATTEMPT |o--o| SKILL_EVIDENCE : produces
    CODE_REVIEW |o--o| SKILL_EVIDENCE : produces
    AI_JOB ||--o{ AI_CALL_LOG : records
```

## 2. Tables

### Profile
| Table | Main columns |
|---|---|
| `profile` | full_name, contact fields, location, target_role, target_locations, start_date, weekly_availability (`jsonb`, minutes per weekday), document_languages, github_username |
| `experience` | type (education, work, project), title, organisation, start_date, end_date, description, source (cv, interview, user), confirmed |
| `uploaded_file` | kind (cv), filename, mime_type, bytes, sha256, uploaded_at |
| `interview_session` | status (active, paused, done), started_at |
| `interview_turn` | session_id, position, question, answer, skipped |

### Catalog
| Table | Main columns |
|---|---|
| `skill` | slug (unique), name, category, description, level_criteria, estimated_hours, proof_methods, source (catalog, user), active |
| `skill_alias` | skill_id, alias (unique, lower case), language |
| `skill_prerequisite` | skill_id, prerequisite_id (no cycles, checked on load) |
| `study_task_template` | skill_id, position, title, instructions, minutes (≤ 50), source |

### Postings and applications
| Table | Main columns |
|---|---|
| `posting` | title, company, location, source (paste, search), url, raw_text, text_hash (unique), language, status (new, saved, target, dismissed, closed), found_at, last_checked_at, report (`jsonb`) |
| `requirement` | posting_id, raw_text, skill_id (nullable), importance (must, nice), mapping_status (mapped, unknown, ignored), edited_by_user |
| `application` | posting_id (unique), status (to_apply, applied, interview, offer, rejected, withdrawn), applied_on, follow_up_on, interview_at, notes |
| `generated_document` | posting_id, type (cv, cover_letter), language, content (`jsonb`), docx, pdf, confirmed_at, created_at |

An unknown term is a `requirement` with `mapping_status = unknown`; no separate table is needed. When the user resolves it, an alias is added.

### Proof
| Table | Main columns |
|---|---|
| `skill_evidence` | skill_id, level (claimed, tested, demonstrated), source (cv, interview, user, quiz, review), quiz_attempt_id, code_review_id, summary, created_at, revoked_at |
| `quiz_attempt` | skill_id, status, score, passed, started_at, finished_at |
| `quiz_question` | attempt_id, position, question, rubric, answer, points, feedback |
| `repository` | full_name (unique), url, default_branch, head_sha, summary, fetched_at |
| `code_review` | repository_id, skill_id, commit_sha, verdict (shown, partial, not_shown), citations (`jsonb`: path, start_line, end_line, note), authorship_share, passed |
| `review_question` | review_id, position, question, rubric, answer, points, feedback |

A skill's current level is **derived**: the highest level among its evidence rows that are not revoked. It is not stored, so it cannot drift.

### Planning
| Table | Main columns |
|---|---|
| `learning_plan` | start_date, end_date (start + 60 days), status (active, ended); at most one active |
| `daily_plan` | learning_plan_id, date (unique), available_minutes, reduced |
| `plan_task` | daily_plan_id, skill_id, template_id, title, minutes, tier (floor, target, roof), status (planned, done, skipped), completed_at |
| `daily_log` | daily_plan_id (unique), energy (1–5), satisfaction (1–5), note, obstacles, logged_at |

A past day with planned tasks and no log or completion is shown as missed; nothing has to be written for it.

### AI and settings
| Table | Main columns |
|---|---|
| `ai_job` | type, status (queued, running, succeeded, failed), input_ref, error_code, created_at, finished_at |
| `ai_call_log` | job_id (nullable), flow, model, input_tokens, output_tokens, cache_read_tokens, cache_write_tokens, web_searches, cost_usd (`numeric(10,6)`), stop_reason, created_at |
| `app_setting` | key, value (monthly cap, model per flow, acknowledged data notices). Never secrets |

Prompts and responses are not stored in the call log.

**Built in milestone 2** (`V2__catalog_evidence_postings_ai_log.sql`): `skill`, `skill_alias`, `skill_evidence`, `posting`, `requirement`, `ai_call_log`. The catalog columns `description`, `level_criteria`, `estimated_hours`, `proof_methods`, and the tables for prerequisites and task templates, arrive with the milestones that use them. `posting` also has `analysed_at` and `dropped_terms`; `source`, `url`, `report` and `last_checked_at` arrive with job search. Posting analysis runs inside the request, so there is no `ai_job` table yet.

## 3. Indexes

- `requirement (posting_id)`, `requirement (skill_id)`
- `skill_evidence (skill_id) WHERE revoked_at IS NULL`
- `posting (status)`, unique `posting (text_hash)`
- `application (status, follow_up_on)`
- `daily_plan (date)`, `plan_task (daily_plan_id)`
- `ai_call_log (created_at)` for monthly spend
- Unique `learning_plan (status) WHERE status = 'active'`

## 4. Transaction boundaries

| Operation | In one transaction |
|---|---|
| Save posting analysis | Posting and all its requirements |
| Finish quiz or review | Result, questions and evidence |
| Confirm profile draft | Profile, experience and claimed evidence |
| Build today's plan | Daily plan and tasks; idempotent per date |
| Import | Everything, or nothing |

External calls happen outside transactions.

## 5. Deletion

Personal tables cascade from their parent. "Delete all data" clears every table except catalog rows with `source = catalog`. Deleting a posting removes its requirements, documents and application after confirmation.

## 6. Use by journey

| Journey (see PRD) | Tables |
|---|---|
| J1 First run | profile, experience, uploaded_file, interview_session, interview_turn, repository, skill_evidence |
| J2 Check a posting | posting, requirement, skill, skill_alias |
| J3 Find jobs | posting, requirement, ai_job |
| J4 Study day | learning_plan, daily_plan, plan_task, daily_log, study_task_template, skill_prerequisite |
| J5 Prove a skill | quiz_attempt, quiz_question, repository, code_review, review_question, skill_evidence |
| J6 Apply | generated_document, application |
| J7 Own your data | ai_call_log, app_setting, and all tables for export and deletion |
