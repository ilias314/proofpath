# Proofpath: Decisions, Risks and Open Questions

## Decided in product discovery (December 2026)

| # | Decision | Why | Cost of the choice |
|---|---|---|---|
| D1 | Career engine instead of a life operating system | A focused product can be finished and judged | Finance, fitness and university features are dropped from v1 |
| D2 | First user: CS student in Germany | The developer can judge whether advice is right | Narrow audience |
| D3 | Core loop: postings → gaps → tasks → proof → CV | Connects what separate tools do not | Every part must work for the loop to matter |
| D4 | Skill levels claimed, tested, demonstrated | A CV claim must survive an interview | More to build than a checkbox |
| D5 | Demonstrated needs cited review and code questions | Tests understanding, not only that code exists | More tokens; needs evaluation |
| D6 | Curated skill catalog with AI mapping | Consistent, testable scores | Someone maintains the catalog |
| D7 | AI web search with paste-in fallback | Works with any job board, no scraping | Costs money; results can be incomplete |
| D8 | Claude API first, Ollama later | Quality and built-in search | Needs a paid account; data leaves the machine for AI steps |
| D9 | Java, Spring Boot, React | Matches the target jobs | Harder to package than Node |
| D10 | PostgreSQL with Docker Compose | Realistic backend practice | Users need Docker |
| D11 | Onboarding: CV, GitHub, adaptive interview | Real material, fast value | CV parsing and GitHub integration |
| D12 | Floor, target, roof without penalties | Keeps momentum after bad days | Less pressure than streaks |
| D13 | Readiness score and 60-day goal, no job promise | Honest and measurable | A weaker slogan |
| D14 | v1 adds application tracker and document export | Both follow naturally from stored postings | Longer v1 |
| D15 | Focused AI flows, no chat in v1 | Each step testable | Less impressive demo |
| D16 | Standalone, no Notion integration | Other users have no such setup | Some double entry for the first user |
| D17 | English interface; documents in German or English | Readable project, usable applications | No German interface |

## Proposed while writing these documents, approved 25 December 2026

These were not part of product discovery; the owner approved all of them on review.

| # | Decision | Reason |
|---|---|---|
| P1 | Daily plans are built by rules, not by AI | Free, predictable, testable; differs from the original brief, which asked for AI-generated plans |
| P2 | Score weights must-have 2, nice-to-have 1; claimed counts 0 | Matches "tested or demonstrated" |
| P3 | Quiz pass mark 80 %, 8 questions, retake next day | Simple starting rule |
| P4 | Default monthly AI cap $15 | Above typical use, below heavy use |
| P5 | No Zustand or Recharts until needed | Avoids unused dependencies |
| P6 | Single user, no accounts, localhost only | Matches local-first |
| P7 | Contact details added locally to documents | Less personal data sent |
| P8 | Evaluation targets in AI_DESIGN §8 | A bar to judge quality against |
| P9 | Draft emails are not in v1 | Gmail was left out of the v1 extras; follow-up dates remain |

## Changed after review (25 December 2026)

| # | Decision | Why | Cost of the choice |
|---|---|---|---|
| D18 | Ollama is the default provider; the Claude API is opt-in. Replaces D8 | A learning project should cost nothing to run | Weaker extraction; needs a capable computer; job search (A4, A5) needs a free search source, to be designed in milestone 6 |

## Risks

| Risk | Likelihood | Impact | Response |
|---|---|---|---|
| Scope too large for one student | High | High | Milestone 2 is useful alone; cut from the end (documents, search) |
| Code review credits skills wrongly | Medium | High | Citation checks, code questions, labelled test set |
| Search misses postings or returns closed ones | High | Medium | Show source and check date; keep paste-in |
| Posting mapping errors distort the score | Medium | High | Editable list, source highlighting, evaluation |
| Prompt injection from postings or code | Medium | Medium | No write tools, schemas, validation, injection tests |
| AI cost surprises a user | Medium | Medium | Cap, estimate before search, visible spend |
| Provider API or price changes | Medium | Medium | One interface, configuration for models and prices |
| Catalog goes out of date | High | Medium | Unknown terms show what is missing |
| Docker stops people trying it | Medium | Medium | Clear README and a recording |
| Building competes with study and applications | Medium | High | Owner's call; milestones can pause at any boundary |

## Open questions

1. CV template design: one layout or a German and an international one?
2. Should the CV include a photo, as some German applications do?
3. Final model per flow, after evaluation.
4. Who writes and reviews the catalog, and in what order are skills added?
5. Is "Proofpath" free to use? Trademark and domain have not been checked.
6. Licence for the repository.
7. Are private repositories needed later? That requires a GitHub token design.
8. Provider data retention terms: check and link before release.
