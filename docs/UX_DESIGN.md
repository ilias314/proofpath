# Proofpath: UX Design

## 1. Direction

The interface answers one question first: **what should I do now?** Its idea comes from the task: a student highlights what a posting asks for, then proves each item. Yellow highlighter marks what is asked, green marks what can be shown. No gradients, no mascots, no confetti.

## 2. Navigation

A black rail with icons and labels; below 768 px a bar at the bottom. Five entries, and a page appears in the menu only once it does something.

```text
Home        (the next step: add skills, add a posting, choose a target; then progress)
Postings    (paste, add and analyse in one action, report)
Gaps        (what targets ask for, with the level editable in place)
My skills   (your skills, then one-click adding)
Settings    (AI status, spend and cap, appearance)
```

Today (daily plan) and Applications return to the menu with their milestones.

**Rules.** Each screen has one primary action. A level can be set wherever a skill is shown. Correction controls stay behind "Edit". Terms outside the skill list are collapsed.

**Layout.** The menu and content sit together in one centred column at most 1152 px wide. Screens use two columns from 1024 px where there is enough to fill them.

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
| Background | `#F4F4F4` | `#000000` |
| Surface | `#FFFFFF` | `#111111` |
| Border | `#D6D6D6` | `#2B2B2B` |
| Text | `#111111` | `#F2F2F2` |
| Muted text | `#575757` | `#A3A3A3` |
| Accent | `#2A48D6` | `#93A7FF` |
| Positive | `#0D6E55` | `#4FD1A5` |
| Warning | `#855000` | `#F0B44C` |
| Danger | `#B3261E` | `#FF8A80` |
| Menu rail | `#000000` | `#000000` |
| Rail text | `#C4C4C4` | `#BDBDBD` |
| Highlighter | `#FFD84D` | `#FFD84D` |

`tokens.test.ts` checks text colours against WCAG AA.

- **Type:** Bricolage Grotesque for headings, Atkinson Hyperlegible Next for reading. Both are bundled, with no external font requests. Body 16.
- **Spacing:** 4 px base: 4, 8, 12, 16, 24, 32, 48.
- **Radius:** 8 px controls, 12 px panels.
- **Elevation:** a 1 px border. Shadow only for menus and dialogs.
- **Motion:** 150 ms, ease-out, only to show change; disabled under `prefers-reduced-motion`.
- **Theme:** black (dark) by default; light and follow-the-system are choices in Settings.

Skill levels are shown by label and shape, never colour alone.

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
