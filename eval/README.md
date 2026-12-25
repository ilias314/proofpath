# Posting analysis evaluation

Measures skill extraction against hand-labelled postings. The target, from
[AI_DESIGN](../docs/AI_DESIGN.md#8-evaluation), is precision >= 0.85 and recall >= 0.80 over
20 real German and English postings.

Put one JSON file per posting in `postings/`:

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

`example-invented.json` is made up and only shows the format. It does not count towards the
20 postings.
