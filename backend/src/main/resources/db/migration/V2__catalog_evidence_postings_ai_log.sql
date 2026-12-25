CREATE TABLE skill (
    id       uuid PRIMARY KEY,
    slug     text NOT NULL UNIQUE,
    name     text NOT NULL,
    category text NOT NULL,
    source   text NOT NULL CHECK (source IN ('catalog', 'user')),
    active   boolean NOT NULL DEFAULT true
);

CREATE TABLE skill_alias (
    id       uuid PRIMARY KEY,
    skill_id uuid NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    alias    text NOT NULL UNIQUE CHECK (alias = lower(alias)),
    source   text NOT NULL CHECK (source IN ('catalog', 'user'))
);

CREATE TABLE skill_evidence (
    id         uuid PRIMARY KEY,
    skill_id   uuid NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    level      text NOT NULL CHECK (level IN ('CLAIMED', 'TESTED', 'DEMONSTRATED')),
    source     text NOT NULL CHECK (source IN ('cv', 'interview', 'user', 'quiz', 'review')),
    created_at timestamptz NOT NULL,
    revoked_at timestamptz
);
CREATE INDEX skill_evidence_active ON skill_evidence (skill_id) WHERE revoked_at IS NULL;

CREATE TABLE posting (
    id            uuid PRIMARY KEY,
    title         text,
    company       text,
    location      text,
    language      text,
    raw_text      text NOT NULL,
    text_hash     text NOT NULL UNIQUE,
    status        text NOT NULL CHECK (status IN ('SAVED', 'TARGET', 'DISMISSED')),
    found_at      timestamptz NOT NULL,
    analysed_at   timestamptz,
    dropped_terms text,
    version       bigint NOT NULL
);
CREATE INDEX posting_status ON posting (status);

CREATE TABLE requirement (
    id             uuid PRIMARY KEY,
    posting_id     uuid NOT NULL REFERENCES posting (id) ON DELETE CASCADE,
    raw_text       text NOT NULL,
    skill_id       uuid REFERENCES skill (id),
    importance     text NOT NULL CHECK (importance IN ('MUST', 'NICE')),
    mapping_status text NOT NULL CHECK (mapping_status IN ('MAPPED', 'UNKNOWN', 'IGNORED')),
    edited_by_user boolean NOT NULL DEFAULT false,
    CHECK (mapping_status <> 'MAPPED' OR skill_id IS NOT NULL)
);
CREATE INDEX requirement_posting ON requirement (posting_id);
CREATE INDEX requirement_skill ON requirement (skill_id);

CREATE TABLE ai_call_log (
    id                 uuid PRIMARY KEY,
    flow               text NOT NULL,
    model              text NOT NULL,
    input_tokens       bigint NOT NULL,
    output_tokens      bigint NOT NULL,
    cache_read_tokens  bigint NOT NULL,
    cache_write_tokens bigint NOT NULL,
    cost_usd           numeric(10, 6) NOT NULL,
    stop_reason        text,
    created_at         timestamptz NOT NULL
);
CREATE INDEX ai_call_log_created ON ai_call_log (created_at);
