// Scores posting analysis against the labelled files in eval/postings. Calls the AI provider the app is set to; free with Ollama.
import { readdirSync, readFileSync } from 'node:fs'

const base = process.argv[2] ?? 'http://localhost:8420'
const directory = new URL('./postings/', import.meta.url)

const first = await fetch(`${base}/api/ai/budget`)
const token = /XSRF-TOKEN=([^;]+)/.exec(first.headers.get('set-cookie') ?? '')?.[1]
if (!token) throw new Error('No CSRF cookie received. Is the app running?')
const ai = await first.json()
if (!ai.ready) throw new Error('The AI provider is not ready. With Claude, set an API key.')
console.log(`Evaluating ${ai.provider} / ${ai.model}`)

async function call(method, path, body) {
  const response = await fetch(base + path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token, Cookie: `XSRF-TOKEN=${token}` },
    body: body && JSON.stringify(body),
  })
  const json = response.status === 204 ? null : await response.json()
  if (!response.ok) throw new Error(`${method} ${path}: ${json.detail ?? response.status}`)
  return { status: response.status, json }
}

let correct = 0
let found = 0
let expected = 0

for (const file of readdirSync(directory).filter((name) => name.endsWith('.json') && !name.startsWith('example-'))) {
  const { text, skills } = JSON.parse(readFileSync(new URL(file, directory), 'utf8'))
  const saved = await call('POST', '/api/postings', { text })
  if (saved.status !== 201) {
    console.log(`${file}: skipped, this posting is already in the app`)
    continue
  }
  try {
    const { json } = await call('POST', `/api/postings/${saved.json.id}/analysis`)
    const got = new Set(json.requirements.map((r) => r.skillSlug).filter(Boolean))
    const wanted = new Set(skills)
    const hits = [...got].filter((slug) => wanted.has(slug)).length
    correct += hits
    found += got.size
    expected += wanted.size
    const missed = [...wanted].filter((slug) => !got.has(slug))
    const extra = [...got].filter((slug) => !wanted.has(slug))
    console.log(`${file}: ${hits}/${wanted.size} found; missed [${missed}]; extra [${extra}]`)
  } finally {
    await call('DELETE', `/api/postings/${saved.json.id}`)
  }
}

if (expected === 0) {
  console.log('Nothing was evaluated.')
} else {
  const precision = found === 0 ? 0 : correct / found
  const recall = correct / expected
  console.log(`precision ${precision.toFixed(2)} (target 0.85), recall ${recall.toFixed(2)} (target 0.80)`)
}
