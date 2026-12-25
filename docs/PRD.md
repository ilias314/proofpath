# Proofpath: Product Requirements

Status: draft for review. Related: [ARCHITECTURE](ARCHITECTURE.md), [DATABASE](DATABASE.md), [AI_DESIGN](AI_DESIGN.md), [UX_DESIGN](UX_DESIGN.md), [ROADMAP](ROADMAP.md), [DECISIONS](DECISIONS.md).

## 1. Problem

A computer science student who wants a backend internship usually cannot answer three questions:

1. What do employers actually ask for, in the roles and places I want?
2. Which of those can I really do, and can I show it?
3. What should I do today to close the difference?

Job boards, to-do apps, course sites and CV builders each cover one part. None connects a real posting to today's study task and then to a CV line backed by evidence.

## 2. Product

Proofpath is a local-first career engine:

**postings → required skills → gaps → daily tasks → proof → updated CV**

It does not promise a job. It shows how ready the student is for specific postings, with every number traceable to evidence.

## 3. User

**Primary (v1):** a CS student in Germany looking for a backend or software internship, comfortable running Docker, able to supply an AI provider API key.

The first user is the developer. The product must still make sense to another student with the same goal.

**Not a v1 user:** students of other fields, professionals, people without a PC.

## 4. Goals and non-goals

Goals:
- Give a gap report for a pasted posting within minutes of first start.
- Turn gaps into a daily plan that fits the student's real time.
- Let a skill move from claimed to tested to demonstrated, with a record of why.
- Produce a truthful, tailored CV and cover letter.

Non-goals for v1: managing all areas of life, sending anything on the user's behalf, submitting applications, a general chat assistant, mobile apps, accounts and hosting.

## 5. Scope and priority

| ID | Feature | Priority | Milestone |
|---|---|---|---|
| F1 | Skill catalog (about 60–80 backend skills) | Must | 2 |
| F2 | Paste a posting, map its requirements | Must | 2 |
| F3 | Gap report and readiness score | Must | 2 |
| F4 | Onboarding: CV, GitHub, adaptive interview | Must | 3 |
| F5 | Daily plan (floor, target, roof) and log | Must | 4 |
| F6 | Skill proof: quiz | Must | 5 |
| F7 | Skill proof: code review with questions | Must | 5 |
| F8 | Job search and per-job report | Should | 6 |
| F9 | Application tracker | Should | 6 |
| F10 | CV and cover letter export (Word, PDF) | Should | 7 |
| F11 | AI cost log and monthly cap | Must | 2 (log and cap), 8 (full view) |
| F12 | JSON export and import, full deletion | Must | 8 |

**Later:** Gmail, Google Calendar, chat assistant, habits and XP, local models through Ollama, desktop packaging, other fields of study, university, finance and fitness modules.

## 6. User journeys

**J1. First run.** Start the app → add the API key to the environment file → upload CV → enter GitHub username → answer the interview (pausable, skippable) → review and correct the drafted profile → land on Gaps with a prompt to add a first posting.

**J2. Check a posting.** Paste text → the app extracts requirements and maps them to the catalog → user corrects mistakes and resolves unknown terms → gap report with readiness score → mark the posting as a target.

**J3. Find jobs.** Set role, location and start date → see the estimated cost → run a search → results with link and check date → open one → report (requirements, gaps, readiness, short company summary with sources) → save or dismiss.

**J4. A study day.** Open Today → see floor, target and roof → start the first task → tick tasks → log energy and a note. A missed day is recorded and the plan reschedules.

**J5. Prove a skill.** From a gap, take a quiz (claimed → tested), or choose a repository → review cites files and lines → answer 2–3 questions about that code → skill becomes demonstrated.

**J6. Apply.** From a saved posting, generate CV and cover letter in the posting's language → review and edit → export → record the application with a follow-up date.

**J7. Own your data.** See AI spend, change the cap, export everything, import it on another machine, or delete it.

## 7. Key rules

**Skill levels**

| Level | Earned by | Counts in score | CV |
|---|---|---|---|
| claimed | CV, interview or user statement | No | Only in a "further knowledge" list the user turns on |
| tested | Passed quiz | Yes | May be presented as a strength |
| demonstrated | Cited code review and passed code questions | Yes | May be presented as a strength, with the project |

**Readiness score** (per posting, computed by code, never by the model):

`score = 100 × (weight of requirements at tested or demonstrated) / (weight of all mapped requirements)`

Must-have requirements weigh 2 and nice-to-have 1. The screen also shows the plain count ("6 of 11 must-haves"), how many are demonstrated, and how many requirements could not be mapped. A posting with no mapped requirements has no score.

**Daily plan**
- Floor: one task of at most 25 minutes.
- Target: fills the time the student said they have that day.
- Roof: target plus up to two extra tasks.
- A missed day costs nothing. Unfinished tasks go back to the queue; they are not stacked on tomorrow.
- After two missed days in a row, the target is halved for the next two days.

**60-day plan.** A goal window, not a guarantee. The app states how many open gaps fit into the available hours and which do not.

**Truthfulness.** Generated documents may only use facts in the profile. They must not invent experience, employers, dates or numbers.

## 8. AI cost to the user

Estimates from assumed usage, **not measurements**; real cost could be half or double. Prices: mid-tier model $2 / $10 per million input / output tokens, web search $10 per 1,000 searches (checked December 2026).

| Typical month | Assumed use | Cost |
|---|---|---|
| Job search | 13 scans, about 10 searches, 80k in / 4k out each | $3.90 |
| Code reviews | 8, 80k / 5k | $1.70 |
| Posting analysis | 60, 4k / 1.5k | $1.40 |
| Quizzes | 30, 6k / 2k | $1.00 |
| CVs and cover letters | 15, 10k / 3k | $0.75 |
| **Total** | | **about $9** |

Onboarding adds about $0.50 once. Light use is about $4 a month, heavy use about $20, a full 60-day plan about $20. Using the small model for posting analysis lowers the typical month to about $7.50.

Requirements:
- Analysed postings are cached; the same text is never analysed twice.
- Search runs only when the user asks.
- Every call is logged with tokens and cost.
- Spend is visible and limited by a monthly cap (default $15).
- The app stays usable without a key: viewing, editing, planning and tracking need no AI.

## 9. Quality requirements

- **Privacy:** data stored locally; the app says what leaves the machine before each kind of AI step.
- **Speed:** screens without AI respond in under 300 ms locally; AI steps show progress and can be retried.
- **Reliability:** a failed AI call never leaves half-saved data.
- **Accessibility:** keyboard operable, visible focus, WCAG AA contrast, reduced motion respected.
- **Language:** English interface; documents in German or English to match the posting.

## 10. Success measures

For the first user:
- A gap report from a fresh install in under 10 minutes.
- Study tasks completed on at least 4 days in most weeks.
- At least 5 skills moved to demonstrated within 60 days.
- Applications sent through the tracker with generated documents, edited rather than rewritten.

For the project:
- Extraction and review quality meet the targets in [AI_DESIGN](AI_DESIGN.md#8-evaluation).
- Another student can run it from the README without help.
