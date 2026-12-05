# Task 21 — Project sync: report

Branch `task-21-project-sync`. Docs and `.claude/` only: no source, `rules.md`,
schema or fixture changes. Claude did all three parts; Priyanshu reviewed each.

- Part 1, `docs/STATUS.md`: `7d897ac`
- Part 2, `CLAUDE.md` refresh: `f763872`
- Part 3, project skills: `f52e950`

The PR is not open: `gh` isn't installed in this environment.

## Part 1 — audit and `docs/STATUS.md`

`STATUS.md` lists every task (merged to `main`, with PR numbers and report
files), what's in progress, the recap redesign's 7 pieces and the backlog
(collected from reports' open items).

Found during the audit and decided by Priyanshu:
- The recap redesign had already started: piece 1 (R19 additions) is `dcf96c7`
  on `task-21-recap-redesign`. Marked done in `STATUS.md`.
- `docs/design/recap/` existed only on `backup/task-21-october`. Copied onto
  `task-21-recap-redesign` as `ffa398f` ("Recap designs") and pushed. The
  backup branch's older R19 draft is ignored.
- Task numbers 14 (PR #2 and #4) and 21 (this task and the recap branch) are
  used twice, and PR #9's title says "pieces 1–6a" though it holds 1–8. Left
  as they are.
- No briefs exist for tasks 19, 19b, the CI task, or 12a–12c (unclear whether
  12a–12c ever existed).

## Part 2 — `CLAUDE.md`

Added "Start here", "Where things are" and "Project skills". Rule numbering
points to `rules.md` instead of "R1–R18". "Who writes what" reflects
Priyanshu writing `:app` UI/ViewModel code from chat pieces. The long
"Current phase" history moved to `STATUS.md`, leaving short notes on what
isn't obvious from the code. 186 → 161 lines.

## Part 3 — project skills

In `.claude/skills/`: `contract-change`, `task-report`, `context-snapshot`,
`review`, each a `SKILL.md` with `name` and `description` frontmatter.
There was no `.claude/` folder before, so no `settings.json` to leave alone.
No recap context file is in the repo, so `context-snapshot` follows the
brief's outline; it writes to `docs/context/<feature>-context.md` by default
(Claude's choice — the brief didn't name a path).

## Tests

None run: no code changed.
