# Posting analysis evaluation

Measures skill extraction against hand-labelled postings. The target, from
[AI_DESIGN](../docs/AI_DESIGN.md#8-evaluation), is precision >= 0.85 and recall >= 0.80 over
20 real German and English postings.

Put one JSON file per posting in `postings/`, named `real-01.json`, `real-02.json` and so on.
Git ignores these files, because the posting texts belong to the employers.

```json
{
  "text": "the posting, at least 50 characters",
  "skills": ["java", "spring-boot"]
}
```

`skills` holds the catalog slugs (see `backend/src/main/resources/catalog/skills.yaml`) that
the posting asks for. Label a posting **before** looking at what the model extracts.

With the app and Ollama running:

```sh
node eval/run.mjs                      # or: node eval/run.mjs http://localhost:8420
```

It makes one call per posting, free with Ollama, and deletes the postings it created. A posting you already
have in the app is skipped, so your corrections are never touched.

`example-invented.json` is made up and only shows the format. The script leaves it out.

## Results

| Date | Model | Postings | Precision | Recall |
|---|---|---|---|---|
| 2026-12-30 | qwen2.5-coder:7b | 10, baseline | 0.69 | 0.66 |
| 2026-12-30 | qwen2.5-coder:7b | 10, after tuning | 0.84 | 0.82 |

These are provisional. The target needs 20 postings, the labels are a first draft, not yet
checked by hand, the postings are all German, and the same 10 were used to tune, so expect lower
numbers on new ones.
