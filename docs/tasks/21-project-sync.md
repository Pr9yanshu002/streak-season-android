# Task 21: bring the project's own docs up to date

## Why

Work on this project happens in two places: Claude Code (here, with the repo)
and a Claude chat where Priyanshu plans features and writes code piece by
piece. The chat's notes drifted from the repo: it believed recap work had been
committed when none had. The fix is to make **the repo the single source of
truth**, so any session, here or in chat, starts by reading it.

This task changes **docs and Claude config only. No code, no rules, no
fixtures.**

There are three parts. **Stop after each part** so Priyanshu can review it.

---

## Facts from outside the repo

These come from the chat, not the repo. **The repo wins on any conflict.** If
something below disagrees with git history or a report, say so in your
summary; don't silently pick one.

**How Priyanshu works**
- Since task 19, Priyanshu writes most `:app` code himself, piece by piece. The
  chat explains each piece before he pastes it.
- Claude Code does the following:
    - runs task briefs (`docs/tasks/NN-*.md`) that touch infrastructure, rules or
      many files
    - gathers context snapshots (like the recap context file)
    - reviews work and writes reports in `docs/implementationSessions/`
- Preferences:
    - plain language
    - expected behaviour explained before code
    - pragmatic, minimal changes
    - no abstraction without a current use

**Recap redesign: planned, not started**
- No recap redesign code exists yet. Designs are in `docs/design/recap/` (10
  cards; 09 replaces 01 and 10 replaces 08 on a failed strict arc).
- Decisions already made:
    - Cards move horizontally: tap left or right, or swipe. A segmented bar is
      sized to the actual card count (5–8, because empty cards are skipped).
    - Units are shown as typed, with grouping ("241,000 ml"). Durations read
      "41 h 20 min".
    - "Run it again" shows on both completed and failed arcs.
- Planned order:
    1. R19 additions in `rules.md`: day states over the recap period; the best
       streak run (first and last date, rest dates in it, earliest on a tie); the
       hardest week's first and last dates inside the period; a season breakdown
       (complete, partial and missed over R8's counted set, adding up to
       `countedDays`, plus rest counted separately); and the failure date and its
       state
    2. `:domain` `Recap` gains those fields, with tests
    3. `RecapScreenData` gains `plannedDays`, `strictness` and each milestone's
       day number, and returns null for an unknown arc id instead of crashing
    4. UI state: format helpers, card types, `toUiState()`, tests
    5. story frame: pager, segmented bar, ×, tap zones
    6. card composables, with light and dark previews
    7. walk-through, review, report, PR

**Backlog (not scheduled)**
- B5, B6 and B13, deferred from the task 19b review (see that report)
- counter step size
- R7 (sealing) enforced on writes
- greying out − and + at their limits
- the iOS port

---

## Part 1: audit and `docs/STATUS.md`

Read `git log --all`, the branches, every report in
`docs/implementationSessions/`, every brief in `docs/tasks/`, `CLAUDE.md`,
`contract/rules.md` (headings are enough) and `docs/design/`.

Write `docs/STATUS.md`, at most about 80 lines:

- **Done:** each task, one line: number, title, merged or not (and on which
  branch if not), and its report file.
- **In progress:** what's started but not merged. Currently expected: nothing,
  apart from the recap plan above.
- **Next:** the recap redesign with its 7 pieces as a checklist, all unticked.
- **Backlog:** the list above, plus anything you find in reports' "follow-ups"
  sections that isn't done.
- **Last updated:** date, and which commit.

Then, in your summary (not in the file), list:
- every way the current `CLAUDE.md` is out of date or wrong
- any conflict between the facts above and the repo
- any unmerged branch or uncommitted change

**Stop.**

---

## Part 2: update `CLAUDE.md`

Keep what's still true; it's well written. Change only what's stale. Expected:

- The rules now run R1–R21 (or whatever `rules.md` says). Don't hard-code a
  number that will go stale; say "numbered rules" and point to `rules.md`.
- **Who writes what:** reflect the current way of working above. Priyanshu
  writes `:app` UI and ViewModel code from chat-explained pieces. Claude Code
  should not "finish" a piece he is writing unless asked.
- Add a short **"Start here"** section at the top: read `docs/STATUS.md` first;
  update it at the end of every task or piece.
- Add a **"Where things are"** section that lists `docs/tasks/`,
  `docs/implementationSessions/`, `docs/design/<screen>/`, the theme and
  `ui/components/`. Check the real paths.
- Point to the skills from Part 3 in one line each.
- Keep it under about 150 lines. Details belong in `STATUS.md`, reports or
  skills, not here.

Show the diff in your summary. **Stop.**

---

## Part 3: project skills

Create these in `.claude/skills/<name>/SKILL.md`, each with `name` and
`description` frontmatter. The description decides when the skill is used, so
make it say **when**. Keep each one short: steps and checks, no essays.

1. **`contract-change`**: for any change to behaviour covered by `rules.md`.
    - Order: `rules.md` → `:domain` → `:app`, with a stop after each part.
    - Number new rules after the highest one; never renumber.
    - Reference rule numbers in comments and commits.
    - Fixtures change only when `resolve()` changes.
    - No rule logic is left in `:app`.
2. **`task-report`**: at the end of a task or piece. It writes
   `docs/implementationSessions/task-NN-report.md` in the same format as the
   existing reports (copy their sections), then updates `docs/STATUS.md`.
3. **`context-snapshot`**: when Priyanshu asks for context on a screen or
   feature to take to the chat. It writes a read-only markdown file with:
    - verbatim source of the relevant files
    - the relevant `rules.md` sections, verbatim
    - signatures of the shared components and engine functions involved
    - the designs compared with what the code provides
    - anything odd found along the way

   Use the existing recap context file as the model if it's in the repo;
   otherwise follow this outline. It changes no code.
4. **`review`**: when asked to review a change or a branch. Checklist:
    - no rule logic in `:app`
    - no clock read in `:domain`
    - `:domain` has no Android imports
    - every write bumps `updated_at`, and nothing is hard-deleted
    - copy unchanged unless the brief says so
    - plurals ("1 day")
    - dates and number formats use the device locale, read at call time, not
      cached at file load
    - light and dark previews for new composables
    - tests for new logic

   The output is a numbered findings list, with severity, file and line. It
   changes no code.

If `.claude/settings.json` exists, leave it alone. Report what's in it.

**Stop.** Summarise the files created.

---

## Constraints

- Docs and `.claude/` only. No source, `rules.md`, schema or fixture changes.
- Don't invent history. If you can't tell whether something was merged, say
  "unclear" in `STATUS.md` and list it in your summary.
- One commit per part:
    - `Task 21 part 1: STATUS.md`
    - `Task 21 part 2: CLAUDE.md refresh`
    - `Task 21 part 3: project skills`