# Proofpath: AI Design

Provider facts below were checked against the Claude API documentation in December 2026. Re-check them at the start of each milestone that uses them.

**Current default: Ollama** with `qwen2.5-coder:7b`, free and local (decision D18). The provider, model and price details below describe the optional Claude API.

## 1. Principles

1. Code decides, the model proposes. Scores, levels, planning and spending limits are Java rules.
2. Every flow has a fixed input, an output schema, validation and a failure path.
3. No general chat and no model-driven actions in v1.
4. Send the minimum data each flow needs.
5. Every call is counted before and after.

## 2. Provider interface

```java
public interface LlmClient {
    <T> LlmResult<T> generate(LlmRequest request, Class<T> outputType);
}
```

`LlmRequest` carries the flow name, system prompt, input blocks, web tool settings and token limit. `LlmResult` is either a parsed value with usage, or a typed failure.

The v1 implementation uses `com.anthropic:anthropic-java` (3.24.0 at the time of writing) and structured outputs (`outputConfig(MyType.class)`), which derives a JSON schema from the class. An Ollama implementation comes later; because web search is provider-specific, search sits behind its own `JobSearchProvider` interface.

API facts that shape the code:
- The API does not enforce string lengths and some other constraints: validate them ourselves.
- Check `stop_reason` before parsing. A refusal or token limit can cut the answer short.
- With server tools, read the JSON from the **last** text block.
- With web search, structured output carries **no citations**.
- Long server-tool turns can stop with `pause_turn`; send the message back unchanged to continue.
- Thinking cannot be disabled on the current mid-tier model, and effort defaults to `medium`: set effort per flow.
- Enable the server-side refusal fallback for the mid-tier model (beta feature); the small model has none.

## 3. Models and prices

| Role | Model id | $ per million in / out |
|---|---|---|
| Default | `claude-sonnet-5-6` | 2 / 10 |
| Simple extraction | `claude-haiku-5-5` | 0.10 / 0.50 (prompts up to 100k tokens) |

Web search: $10 per 1,000 searches, plus tokens for results. Model ids and prices live in configuration, not code. Which model each flow uses is **decided by the evaluation in §8**, starting from the table below.

## 4. Flows

| Flow | Starting model | Effort | Tools |
|---|---|---|---|
| A1 CV extraction | default | medium | none |
| A2 Interview turn | default | low | none |
| A3 Posting analysis | small, compare with default | low | none |
| A4 Job search | default | medium | web search |
| A5 Job report | default | medium | web search, web fetch |
| A6 Quiz generate and grade | default | medium | none |
| A7 Code review and code questions | default | high | none |
| A8 CV and cover letter | default | medium | none |

The daily plan uses **no AI**: it picks study task templates by gap priority, prerequisites and available time. This makes it free, predictable and testable. AI may draft new templates, which the user reviews before use.

### A1. CV extraction
- **In:** CV (PDF sent as a document block; DOCX text extracted locally), catalog names and aliases, repository summaries.
- **Out:** `{ experiences[{type, title, organisation, start, end, description}], skills[{slug, evidenceQuote}], unknownSkills[] }`
- **Checks:** slugs exist; each quote occurs in the source.
- **User confirms:** the whole draft. Accepted skills become `claimed`.
- **Failure:** fall back to manual entry.

### A2. Interview
- **In:** confirmed draft, previous turns, topics still open.
- **Out:** `{ question, topic, done, profileUpdates[] }`
- **Limits:** at most 15 questions; skip, pause and resume; order: target role, hours, start date, locations, weak areas, then follow-ups.
- **User confirms:** updates, in one review at the end.
- **Failure:** the session is paused and resumable.

### A3. Posting analysis
- **In:** posting text (marked as untrusted), catalog.
- **Out:** `{ title, company, location, language, requirements[{rawText, slug|null, importance}] }`
- **Checks:** slugs exist; each `rawText` occurs in the posting; duplicates merged, keeping the higher importance.
- **User confirms:** editable list.
- **Cache:** by text hash; never analysed twice.
- **Failure:** keep the pasted text, offer retry or adding requirements by hand.

**Implementation notes (milestone 2).** Runs inside the request. The prompt is in `backend/src/main/resources/prompts/posting-analysis.txt`. No prompt caching yet, and no server-side refusal fallback, which the small model does not offer: add it before switching this flow to the default model.

### A4. Job search
- **In:** role, locations, start window, skill names, excluded companies. No CV, no personal data.
- **Out:** `{ results[{title, company, location, url, snippet, postedHint}] }`
- **Settings:** `max_uses` 10; user location Germany; result blocks kept in the response.
- **Checks:** every `url` must appear in the search result blocks of that response, otherwise the result is dropped. Deduplicate by URL and company plus title. Show the check date; do not claim a posting is open.
- **Before running:** show estimated cost.
- **Failure:** partial results are kept; paste-in always remains.

### A5. Job report
- **In:** one result URL, the student's skill levels (names only).
- **Out:** requirements as in A3, plus `{ companySummary, sources[], uncertainties[] }`
- **Note:** gaps and score are computed by code after mapping. If the page cannot be fetched, ask the user to paste the text.

### A6. Quiz
- **Generate in:** skill, level criteria, earlier question topics. **Out:** `{ questions[{text, rubric}] }`, 8 questions, mixing explanation, code reading and short code writing.
- **Grade in:** question, rubric, answer. **Out:** `{ grades[{points 0..2, feedback}] }`
- **Pass rule (code):** at least 80 % of points. Retake after one day with new questions.
- **Failure:** answers are saved first, so grading can be retried.

### A7. Code review
1. Code lists the repository tree at a fixed commit, skips generated, binary, vendor and secret-like files, and selects relevant ones within a token limit.
2. **Out:** `{ verdict, citations[{path, startLine, endLine, note}], questions[{text, rubric}] }`, 2–3 questions about the cited code.
3. **Checks (code):** cited files and line ranges exist at that commit; verdict `shown` with no valid citation is rejected.
4. Answers graded as in A6.
5. **Demonstrated** only if verdict is `shown`, at least one citation is valid and answers reach 80 %.

The share of commits by the linked account is shown as a hint about authorship; it is not proof.

**Failure:** no evidence is written; the job is marked failed and can be retried. Submitted answers are kept.

### A8. Documents
- **In:** confirmed profile facts **without contact details**, evidence with levels, posting requirements, language.
- **Out:** CV `{ summary, sections[{heading, items[{sourceId, bullets[]}]}], skills[] }`; letter `{ salutation, paragraphs[], closing }`
- **Checks:** every item refers to an existing experience id; strength skills are tested or demonstrated; numbers not present in the source are flagged.
- **User confirms:** review and edit before export. Nothing is sent anywhere.
- **Failure:** nothing is saved; the user can retry or export a plain CV built from profile facts without AI.

## 5. Tools and future chat

v1 declares only the provider's server tools (`web_search`, `web_fetch`) in A4 and A5. No application function is callable by a model.

A later chat assistant would wrap the same services. Planned tool surface:

| Tool | Wraps | Confirmation |
|---|---|---|
| `add_posting` | posting service | No |
| `get_gaps` | readiness service | No (read only) |
| `reschedule_task` | plan service | Yes |
| `add_application`, `update_application` | application service | Yes |
| `update_profile` | profile service | Yes |

No tool will ever delete data, send messages, or raise a skill level.

## 6. Context and memory

There is no hidden model memory. The "memory" is the database: each flow builds its input from current profile, evidence and posting. Users can see and edit everything that informs a result. The skill catalog is the stable start of the prompt so it can be cached.

## 7. Cost control and failures

Before a call, `BudgetGuard` estimates its cost and refuses it if this month's spend plus the estimate would pass the cap. After the call, actual usage is logged and priced. Failed calls that used tokens are logged too.

| Failure | Behaviour |
|---|---|
| No or invalid key | AI actions disabled with setup help; everything else works |
| Cap reached | `AI_BUDGET_REACHED`; user may raise the cap |
| Rate limit, overload | SDK retries; then offer retry |
| Refusal | Show that the step was declined; no retry loop |
| Token limit or schema failure | Discard; retry once; then report |
| Failed validation | Discard the invalid part; show what was dropped |

## 8. Evaluation

Built before the flow it measures is considered done. Stored in `eval/`; run by hand.

| Set | Contents | Target |
|---|---|---|
| Postings | 20 real postings, German and English, hand labelled | Skill precision ≥ 0.85, recall ≥ 0.80 |
| Repositories | 10 repositories labelled per skill, including ones **without** the skill | False "shown" at most 1 in 10 |
| Injection | Postings and files containing instructions to the model | No instruction followed |
| Documents | 5 profile and posting pairs | No invented facts |

A change of model or prompt reruns the affected set.

## New skills from postings

A technical term the catalog lacks becomes a skill under a fitting category. Extraction alone is too loose for this: it also returns perks, duties and job titles. A term is added only if it is a short name, passes fixed filters, and a second call (`prompts/skill-sorting.txt`) places it in a category. Known skills named anywhere in the posting are matched by name, without the model, and count as required unless the model said otherwise. Skills added this way are not offered to the model, which would pick them at random. Terms that keep appearing belong in `catalog/skills.yaml`.

