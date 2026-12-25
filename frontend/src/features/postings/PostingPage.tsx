import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router";
import { z } from "zod";
import { RequirementMeter } from "../../components/ui/Meter";
import { ErrorNotice, Loading } from "../../components/ui/Notice";
import { PageHeader } from "../../components/ui/PageHeader";
import { ReadinessScore } from "../../components/ui/ReadinessLine";
import {
  button,
  control,
  heading,
  linkButton,
  list,
  panel,
  primaryButton,
} from "../../components/ui/styles";
import { getJson, send, sendJson } from "../../lib/api";
import {
  aiSchema,
  type Detail,
  detailSchema,
  skillsSchema,
} from "../../lib/schemas";
import { PostingSource } from "./PostingSource";
import { type RequirementChange, RequirementRow } from "./RequirementRow";

const createdSkillSchema = z.object({ slug: z.string(), name: z.string() });

export function PostingPage() {
  const { id = "" } = useParams();
  const location = useLocation();
  const notice = z.object({ notice: z.string() }).safeParse(location.state)
    .data?.notice;
  const [editing, setEditing] = useState(false);
  const url = `/api/postings/${encodeURIComponent(id)}`;
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const posting = useQuery({
    queryKey: ["postings", id],
    queryFn: () => getJson(url, detailSchema),
  });
  const skills = useQuery({
    queryKey: ["skills"],
    queryFn: () => getJson("/api/skills", skillsSchema),
  });

  const ai = useQuery({
    queryKey: ["ai", "budget"],
    queryFn: () => getJson("/api/ai/budget", aiSchema),
  });

  async function refresh(detail: Detail) {
    queryClient.setQueryData(["postings", id], detail);
    // Other postings, gaps and the skill list can all change with a correction.
    await queryClient.invalidateQueries();
  }

  const analyse = useMutation({
    mutationFn: () =>
      sendJson(
        "POST",
        posting.data?.summary.analysed
          ? `${url}/analysis?again=true`
          : `${url}/analysis`,
        detailSchema,
      ),
    onSuccess: refresh,
    // A failed call is still logged and may have cost money.
    onError: () => queryClient.invalidateQueries({ queryKey: ["ai"] }),
  });
  const update = useMutation({
    mutationFn: (
      changes: Partial<Pick<Detail["summary"], "status" | "title" | "company">>,
    ) =>
      sendJson("PUT", url, detailSchema, {
        title: posting.data?.summary.title,
        company: posting.data?.summary.company,
        status: posting.data?.summary.status,
        ...changes,
      }),
    onSuccess: refresh,
  });
  const change = useMutation({
    mutationFn: (input: { requirementId: string; change: RequirementChange }) =>
      sendJson(
        "PATCH",
        `${url}/requirements/${input.requirementId}`,
        detailSchema,
        input.change,
      ),
    onSuccess: refresh,
  });
  const remove = useMutation({
    mutationFn: (requirementId: string) =>
      sendJson("DELETE", `${url}/requirements/${requirementId}`, detailSchema),
    onSuccess: refresh,
  });
  const createSkill = useMutation({
    mutationFn: async (input: { requirementId: string; name: string }) => {
      const skill = await sendJson(
        "POST",
        "/api/catalog/skills",
        createdSkillSchema,
        {
          name: input.name,
        },
      );
      return sendJson(
        "PATCH",
        `${url}/requirements/${input.requirementId}`,
        detailSchema,
        {
          skillSlug: skill.slug,
        },
      );
    },
    onSuccess: refresh,
  });
  const add = useMutation({
    mutationFn: (input: {
      rawText: string;
      skillSlug: string;
      importance: "MUST";
    }) => sendJson("POST", `${url}/requirements`, detailSchema, input),
    onSuccess: refresh,
  });
  const destroy = useMutation({
    mutationFn: () => send("DELETE", url),
    onSuccess: async () => {
      await navigate("/postings");
      queryClient.removeQueries({ queryKey: ["postings", id] });
      await queryClient.invalidateQueries();
    },
  });

  if (posting.isPending) {
    return <Loading />;
  }
  if (posting.isError) {
    return <ErrorNotice error={posting.error} />;
  }
  const { summary, requirements, text, droppedTerms } = posting.data;
  const busy = change.isPending || remove.isPending || createSkill.isPending;
  const isTarget = summary.status === "TARGET";
  const unknown = requirements.filter((item) => item.status === "UNKNOWN");
  const known = requirements.filter((item) => item.status !== "UNKNOWN");
  const groups = [
    ["Must-have", known.filter((item) => item.importance === "MUST")],
    ["Nice-to-have", known.filter((item) => item.importance === "NICE")],
  ] as const;
  const row = (requirement: (typeof requirements)[number]) => (
    <RequirementRow
      key={requirement.id}
      requirement={requirement}
      skills={skills.data ?? []}
      busy={busy}
      editing={editing}
      onChange={(next) => {
        change.mutate({ requirementId: requirement.id, change: next });
      }}
      onRemove={() => {
        remove.mutate(requirement.id);
      }}
      onCreateSkill={(name) => {
        createSkill.mutate({ requirementId: requirement.id, name });
      }}
    />
  );

  return (
    <>
      <Link to="/postings" className={`${linkButton} mb-4`}>
        ‹ All postings
      </Link>
      <PageHeader
        title={summary.title ?? "Untitled posting"}
        subtitle={[summary.company, summary.location]
          .filter(Boolean)
          .join(", ")}
      />

      <div className="mb-8">
        <ReadinessScore readiness={summary.readiness} />
        <div className="mt-4">
          <RequirementMeter requirements={requirements} />
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-3">
        {!summary.analysed && (
          <button
            type="button"
            className={primaryButton}
            disabled={analyse.isPending}
            onClick={() => {
              analyse.mutate();
            }}
          >
            {analyse.isPending ? "Analysing…" : "Analyse with AI"}
          </button>
        )}
        <button
          type="button"
          className={summary.analysed && !isTarget ? primaryButton : button}
          aria-pressed={isTarget}
          onClick={() => {
            update.mutate({ status: isTarget ? "SAVED" : "TARGET" });
          }}
        >
          {isTarget ? "✓ Target" : "Set as target"}
        </button>
      </div>
      <p className="mt-2 max-w-prose text-muted">
        {isTarget
          ? "This posting counts towards your gaps."
          : "Targets are the postings you are working towards. They decide your gaps."}
      </p>
      {!summary.analysed && (
        <p className="max-w-prose text-muted">
          {ai.data?.provider === "anthropic"
            ? "Analysing sends this posting and the skill list to the Claude API. Your profile is not sent."
            : "Analysis runs on your computer. It is free and can take a minute the first time."}
        </p>
      )}

      {notice !== undefined && !summary.analysed && !analyse.isError && (
        <p role="alert" className="mt-2 text-danger">
          {notice}
        </p>
      )}
      {[analyse, update, change, remove, createSkill, add, destroy].map(
        (mutation, index) => (
          <ErrorNotice key={index} error={mutation.error} />
        ),
      )}
      {droppedTerms.length > 0 && (
        <p className="mt-2 text-warning">
          Left out because the text does not contain them:{" "}
          {droppedTerms.join(", ")}
        </p>
      )}

      <section
        className={`${panel} mt-8`}
        aria-labelledby="requirements-heading"
      >
        <div className="flex items-center justify-between gap-3">
          <h2 id="requirements-heading" className={heading}>
            What they ask for
          </h2>
          {requirements.length > 0 && (
            <button
              type="button"
              className={linkButton}
              onClick={() => {
                setEditing(!editing);
              }}
            >
              {editing ? "Done" : "Edit"}
            </button>
          )}
        </div>
        {requirements.length === 0 ? (
          <p className="text-muted">
            Nothing yet. Analyse the posting or add skills below.
          </p>
        ) : (
          <p className="text-muted">Set your level next to each skill.</p>
        )}
        {groups.map(
          ([label, items]) =>
            items.length > 0 && (
              <div key={label} className="mt-5">
                <h3 className="font-semibold">{label}</h3>
                <ul className={list}>{items.map(row)}</ul>
              </div>
            ),
        )}
        {unknown.length > 0 && (
          <details className="mt-5 border-t border-border/60 pt-3">
            <summary className="min-h-11 cursor-pointer py-2 font-semibold">
              Not in the skill list ({unknown.length})
            </summary>
            <p className="text-muted">
              These do not count towards your score. Match the ones that matter
              and ignore the rest.
            </p>
            <ul className={list}>{unknown.map(row)}</ul>
          </details>
        )}
        {(editing || requirements.length === 0) && (
          <label className="mt-4 flex flex-wrap items-center gap-3 border-t border-border/60 pt-4">
            Add a skill
            <select
              className={control}
              value=""
              disabled={add.isPending}
              onChange={(event) => {
                const skill = skills.data?.find(
                  (item) => item.slug === event.target.value,
                );
                if (skill) {
                  add.mutate({
                    rawText: skill.name,
                    skillSlug: skill.slug,
                    importance: "MUST",
                  });
                }
              }}
            >
              <option value="">Choose a skill…</option>
              {skills.data?.map((skill) => (
                <option key={skill.slug} value={skill.slug}>
                  {skill.name}
                </option>
              ))}
            </select>
          </label>
        )}
      </section>

      <details className={`${panel} mt-4`}>
        <summary className="cursor-pointer text-xl font-semibold">
          Original text
        </summary>
        <div className="mt-4">
          <PostingSource
            text={text}
            quotes={requirements.map((item) => item.rawText)}
          />
        </div>
      </details>

      <details className={`${panel} mt-4`}>
        <summary className="cursor-pointer text-xl font-semibold">
          Title, analyse again or delete
        </summary>
        <form
          key={`${summary.title ?? ""}|${summary.company ?? ""}`}
          className="mt-4 flex flex-wrap items-end gap-3"
          onSubmit={(event) => {
            event.preventDefault();
            const data = new FormData(event.currentTarget);
            update.mutate({
              title: field(data, "title"),
              company: field(data, "company"),
            });
          }}
        >
          <label className="flex flex-col gap-1">
            Title
            <input
              name="title"
              maxLength={200}
              className={control}
              defaultValue={summary.title ?? ""}
            />
          </label>
          <label className="flex flex-col gap-1">
            Company
            <input
              name="company"
              maxLength={200}
              className={control}
              defaultValue={summary.company ?? ""}
            />
          </label>
          <button type="submit" className={button}>
            Save
          </button>
        </form>
        <div className="mt-4 flex gap-6 border-t border-border/60 pt-2">
          {summary.analysed && (
            <button
              type="button"
              className={linkButton}
              disabled={analyse.isPending}
              onClick={() => {
                analyse.mutate();
              }}
            >
              {analyse.isPending ? "Analysing…" : "Analyse again"}
            </button>
          )}
          <button
            type="button"
            className={linkButton}
            onClick={() => {
              update.mutate({
                status: summary.status === "DISMISSED" ? "SAVED" : "DISMISSED",
              });
            }}
          >
            {summary.status === "DISMISSED" ? "Undo dismiss" : "Dismiss"}
          </button>
          <button
            type="button"
            className={`${linkButton} text-danger`}
            onClick={() => {
              if (window.confirm("Delete this posting and its requirements?")) {
                destroy.mutate();
              }
            }}
          >
            Delete
          </button>
        </div>
      </details>
    </>
  );
}

function field(data: FormData, name: string): string {
  const value = data.get(name);
  return typeof value === "string" ? value : "";
}
