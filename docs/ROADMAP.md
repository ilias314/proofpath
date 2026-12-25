# Proofpath: Roadmap

Milestones have no dates. A milestone starts only when the previous one meets its acceptance criteria.

Each milestone follows: define scope → plan → implement → run tests and type checks → review → fix → update docs → report.

**Done means**, for every milestone: criteria below met, tests written and passing, CI green, no placeholder behaviour in shipped features, docs updated.

## 1. Skeleton
Spring Boot, React with TypeScript strict, PostgreSQL, Flyway, Compose, CI, base layout with both themes.

Accept when:
- `docker compose up` shows the app, which reads a value from the database.
- App and database listen on localhost only.
- CI runs type check, lint and tests, including one Testcontainers test.
- Versions are pinned; `.env.example` exists and `.env` is ignored.

## 2. First useful slice: posting → gap report
Skill catalog, hand-edited skill levels, paste a posting, analysis (A3), corrections, unknown terms, readiness score, cost log and cap.

This milestone must be useful on its own.

Accept when:
- A pasted German or English posting gives an editable requirement list and a gap report.
- The score matches the formula in the PRD, proven by unit tests.
- The posting evaluation meets its targets.
- The same text is not analysed twice.
- A call over the cap is refused; a missing key leaves the rest of the app working.

## 3. Onboarding
CV upload, GitHub repository list, extraction (A1), interview (A2), profile review.

Accept when:
- A PDF and a DOCX CV each produce a draft the user can correct.
- Nothing is saved as fact without confirmation.
- The interview survives pause, restart and skipped questions.
- Extracted skills are `claimed` only.

## 4. Daily plan
60-day plan, Today screen, task templates for the most requested skills (at least 20), logging, rescheduling.

Accept when:
- Floor, target and roof respect available time, proven by unit tests.
- Prerequisites come before dependent skills.
- Missed days reschedule without stacking; two in a row halve the target.
- The plan says which gaps do not fit into 60 days.
- Building a plan makes no AI call.

## 5. Proof
5a quizzes (A6), then 5b repository review (A7).

Accept when:
- A passed quiz creates `tested` evidence; a failed one creates none.
- `demonstrated` requires a valid citation and passed answers.
- Invalid file or line citations are rejected.
- The repository and injection evaluations meet their targets.
- Evidence can be inspected and removed.

## 6. Job search and applications
Search (A4), job report (A5), application tracker.

Accept when:
- Every shown result's link appears in the provider's search results.
- Cost is shown before a search; the search request contains no CV or personal data, proven by a test.
- Unreachable pages offer paste-in.
- Applications have status, follow-up date and notes; due follow-ups are visible.

## 7. Documents
Generation (A8), review editor, Word and PDF export.

Start with a short spike comparing the two renderers on one German CV.

Accept when:
- CV and cover letter export in German and English with correct characters.
- Only tested or demonstrated skills appear as strengths.
- No prompt contains contact details.
- The document evaluation finds no invented facts.
- The files open correctly in Word and a PDF reader.

## 8. Release polish
Export, import, deletion, spend view, command menu, demo data, accessibility pass, README with screenshots and a short recording.

Accept when:
- Export then import on an empty install restores the data.
- Delete all leaves no personal data, proven by a test.
- The three end-to-end journeys pass.
- A person who did not build it can run it from the README.

## After v1
Gmail drafts and Calendar, chat assistant, Ollama, habits and XP, desktop packaging, other fields of study, further life modules. Each needs its own design before it starts.
