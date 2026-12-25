# Proofpath: UX Design

## 1. Direction

Calm, precise and fast, in the class of Linear and Things. The interface answers one question first: **what should I do now?** Text and spacing carry the hierarchy; cards, colour and motion are used sparingly. No gradients, no mascots, no confetti.

## 2. Navigation

A frosted top bar; below 768 px a bar at the bottom. Five entries, and a page appears in the menu only once it does something.

```text
Home        (the next step: add skills, add a posting, choose a target; then progress)
Postings    (paste, add and analyse in one action, report)
Gaps        (what targets ask for, with the level editable in place)
My skills   (your skills, then one-click adding)
Settings    (AI status, spend and cap, appearance)
```

Today (daily plan) and Applications return to the menu with their milestones.

**Rules.** Each screen has one primary action. A level can be set wherever a skill is shown. Correction controls stay behind "Edit". Terms outside the skill list are collapsed.

## 3. Screens

The Today, Applications, Proof and posting search sketches below are for later milestones.

### Today
```text
Thursday, 14 January                          Day 12 of 60

FLOOR
 ○ Spring Security: read how the filter chain works    25 min  [Start]

TARGET
 ○ Write an integration test with Testcontainers       40 min
 ○ SQL: join and index exercises                       25 min

ROOF                                                   ▸ show 2 more

Why these: Spring Security is required by 4 of your 5 target postings.
                                                      [Log day]
```
The floor task is visually strongest. Each task explains its reason on demand.

### Gaps
A list of skills required by target postings, ordered by weight: name, how many postings ask, current level, next action (Quiz, Review repo, Plan). A readiness line per target posting sits above it: score, "6 of 11 must-haves", unmapped count.

### Postings
List with company, title, location, score, status and check date. "Paste posting" is the primary button; "Search jobs" shows the estimated cost before running. The report view shows requirements beside the original text, highlighting the source of each, so mistakes are easy to spot and fix.

### Applications
A table grouped by status, with follow-up dates due first. A table, not a drag-and-drop board: fewer moving parts and better for keyboards.

### Profile
Facts, then skills with a level badge. Selecting a skill shows its evidence: what, when, from where, and a way to remove it.

### Proof
A focused, single-column view without the sidebar. One question at a time for quizzes. Reviews show cited code with line numbers next to each question.

## 4. Design tokens

| Token | Light | Dark |
|---|---|---|
| Background | `#F5F5F7` | `#000000` |
| Surface | `#FFFFFF` | `#1C1C1E` |
| Border | `#D2D2D7` | `#38383A` |
| Text | `#1D1D1F` | `#F5F5F7` |
| Muted text | `#6E6E73` | `#98989D` |
| Accent | `#0066CC` | `#2997FF` |
| Positive | `#1A7F4B` | `#4CC38A` |
| Warning | `#9A5B00` | `#E2A53F` |
| Danger | `#C4362C` | `#FF7A70` |

`tokens.test.ts` checks text colours against WCAG AA.

- **Type:** the Apple system font where the device has it, otherwise the bundled Inter. No external font requests. Body 15, section headings 20, page headings 36 to 48, the readiness score 60 to 72. Tabular numbers for scores and times.
- **Spacing:** 4 px base: 4, 8, 12, 16, 24, 32, 48.
- **Radius:** pill buttons, 12 px inputs, 16 px panels.
- **Elevation:** panels differ from the page by colour alone. No borders or shadows on panels. Shadow only for menus and dialogs.
- **Motion:** 120–180 ms, ease-out, only to show change; disabled under `prefers-reduced-motion`.
- **Theme:** follows the system, with a manual override.

Skill levels are shown by label and shape, never colour alone: claimed (outline), tested (half filled), demonstrated (filled).

## 5. Components

shadcn/ui as the base: button, input, textarea, select, dialog, drawer, table, tabs, tooltip, toast, command menu, skeleton. Project components: `TaskRow`, `SkillBadge`, `ReadinessBar`, `PostingSource`, `CitedCode`, `CostNotice`, `EmptyState`, `JobProgress`.

## 6. States

| Situation | What the user sees |
|---|---|
| No profile | One button: upload CV. Manual entry as a link |
| No posting | Explanation in one sentence and "Paste a posting" |
| No plan yet | "Mark a posting as target to build your plan" |
| Missed days | "Welcome back. Here is a smaller day." No red, no counts of failure |
| AI working | Named step and elapsed time; the user can leave the page |
| AI failed | What happened, what was kept, Retry |
| No key or cap reached | Inline notice with the fix; other features stay usable |

## 7. Writing

Short, direct, second person. Say "not yet shown", not "weak". Never imply a guarantee: "You meet 6 of 11 must-haves", not "You are 55 % employable".

## 8. Responsive and accessible

Designed for desktop first, usable from 375 px wide. Full keyboard operation, visible focus, labelled controls, announced status changes, and hit targets of at least 40 px on touch screens.
