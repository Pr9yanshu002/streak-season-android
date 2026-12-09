# Streak Season — Android

A time-boxed self-improvement app. The user defines an "arc": a chapter with a
start date, an end date, a set of daily commitments, and a rule set. When the
arc ends they get a recap.

This app is being built twice — this repo (Kotlin/Compose) and `streak-season-ios`
(Swift/SwiftUI). The two codebases share **no code**. They are kept in agreement
by a set of JSON fixtures that both apps load and assert against.

Note: the product is called "Streak Season", but the domain noun in code is
**arc**. Do not rename it.

## Start here

- Read `docs/STATUS.md` first: what's done, in progress, next, and the backlog.
- Update it at the end of every task or piece (the `task-report` skill does this).
- The repo is the single source of truth. If chat notes disagree with it, the
  repo wins; say so rather than silently picking one.

## Authority

`contract/rules.md` and `contract/schema.sql` are the source of truth.

- Never invent a rule. If behaviour is unspecified, stop and ask.
- If code and `rules.md` disagree, the code is wrong.
- Rules are numbered (R1, R2, …); `rules.md` has the full list. Reference them
  in comments and commit messages.
- `contract/` is a plain folder, not a Gradle module. Do not add it to
  `settings.gradle.kts`.

## Hard rules

- **Never hard-delete.** Set `deleted_at`. This applies to every table.
- **Soft-deleted rows still occupy unique indexes.** Any table with both
  `deleted_at` and a UNIQUE constraint must write via
  `INSERT … ON CONFLICT(<unique cols>) DO UPDATE … SET deleted_at = NULL`,
  never a filtered read followed by a plain insert. Room's `@Upsert` cannot be
  used for these — it matches on the primary key, which is a fresh UUID.
  Affects: entries, days, milestones.
- **Every write bumps `updated_at`.** No exceptions.
- **The rules engine never reads the clock.** No `LocalDate.now()`,
  `System.currentTimeMillis()`, or `Clock.systemDefaultZone()` anywhere in
  `:domain`. `now` is always a parameter. The build will not catch this — it is
  the one thing that has to be watched by hand.
- **`:domain` has no Android dependencies.** It is a `java-library` +
  `kotlin-jvm` module. If something needs `Context`, it belongs in `:app`.
- **Dependencies point one way:** `:app` → `:domain`. Never the reverse.
- **Derived data is never stored.** Day state, streaks, rest-token consumption
  and completion percentage are computed by the engine, not persisted.
- **Dates are `LocalDate` in the domain, `TEXT` ('YYYY-MM-DD') in the DB.**
  Convert at the mapper in `:app`. Never store or pass calendar dates as
  timestamps.

## Module layout

```
app/        Compose UI, Room, DI, notifications, widgets. Full Android.
domain/     Rules engine and models. Pure Kotlin. ~10% of the codebase.
contract/   schema.sql, rules.md, fixtures/, design/. Shared with the iOS repo.
docs/       Status, task briefs, reports, designs and learning notes.
```

`:domain` should stay small. If it exceeds roughly a dozen files, something has
leaked in that belongs in `:app`.

`:domain`'s package root is `dev.priyanshu.arc.domain` (matches the app's
`dev.priyanshu.arc` namespace) — not `com.arc.domain`.

Not in `:domain`: repository interfaces, use-case classes, DI, coroutines.
The engine is a synchronous function over in-memory lists.

## Where things are

- `docs/tasks/NN-*.md`: task briefs.
- `docs/implementationSessions/`: task reports (`task-NN-report.md`), notes,
  and the early session write-ups (`session_N_impl.md`).
- `docs/design/<screen>/`: HTML designs per screen (`today/`, `recap/`), each
  with a `README.md`.
- `docs/notes.md`, `docs/architecture.md`, `docs/learningNotes/`: porting notes
  and walkthroughs for the Swift port.
- `contract/design/tokens.json` (+ `README.md`): design tokens.
- `app/src/main/java/dev/priyanshu/arc/`:
  - `ui/theme/`: `StreakTheme`, colours, type, shapes, `ThemePreview.kt`.
  - `ui/components/`: shared, stateless pieces (`DayDisc`, commitment cards,
    `ProgressPie`, form parts…).
  - `ui/today/`, `ui/create/`, `ui/recap/`, `ui/debug/`: screens.
  - `ui/nav/AppRoute.kt`: the routes (switched on in `MainActivity`).
  - `data/`: Room entities, DAOs, mappers, `ArcRepository`. `di/`: Koin.
- `domain/src/main/java/dev/priyanshu/arc/domain/`: `model/`, `rules/`
  (`RulesEngine`, `Validation`, `recap/`).

## Who writes what

- **Priyanshu writes `:app` UI and ViewModel code** himself, piece by piece,
  from pieces explained in a separate chat. Do not "finish" a piece he is
  writing unless asked. Claude reviews and tests it.
- **Priyanshu writes, Claude reviews only:** the rules engine (`domain/rules/`),
  the repository layer, anything where the Kotlin/Swift comparison is the point.
  Do not implement these even if asked to "finish" something — ask first.
- **Claude Code runs:** task briefs (`docs/tasks/`) that touch infrastructure,
  rules or many files; context snapshots for the chat; reviews; reports in
  `docs/implementationSessions/`.
- **Claude Code writes the tests** for pieces Priyanshu writes (`piece-tests`
  skill), and never changes the code under test.
- **Claude writes, Priyanshu reads:** Gradle config, Room DAOs and entities,
  mappers, DI setup, test harness.
- **Claude writes freely:** fixtures, and the Postgres translation later.

## Project skills (`.claude/skills/`)

- `contract-change`: any change to behaviour covered by `rules.md`.
- `task-report`: at the end of a task or piece; writes the report, updates `STATUS.md`.
- `context-snapshot`: when Priyanshu asks for context on a screen or feature for the chat.
- `review`: when asked to review a change or a branch.
- `piece-tests`: after Priyanshu finishes a piece; writes its tests, never the code.

## Git workflow

- Never commit to `main`. Every change happens on a branch and lands via PR.
- Branch name: `task-<nn>-<short-slug>`, matching the brief in `docs/tasks/`
  (e.g. `task-13-closeout-cleanup`).
- Before starting a task: `git checkout main && git pull`, then create the branch.
- Commit messages start with the task number: `Task 13: ...`.
- At the end of every task, write the "Report back" section to
  `docs/implementationSessions/task-<nn>-report.md`, update `docs/STATUS.md`,
  and commit both with the task's other changes, before opening the PR.
- Open the PR with `gh pr create --base main`. Do not merge it — Priyanshu
  reviews and merges.

## Style

- Pragmatic over pure. No abstraction without a current use.
- No interface with one implementation unless it is being mocked today.
- Explicit over clever. This code gets translated to Swift by hand, so it should
  be readable by someone working line by line.
- Explain expected behaviour before writing code for an unfamiliar system.
- Plain language in comments and explanations.

## Current phase

Phase 1 — Android vertical slice. Local Room DB only. No Supabase, no sync code,
no network. The schema is sync-ready (UUIDs, `updated_at`/`deleted_at`/
`synced_at`, soft deletes) but there is no sync engine and none should be added.

Deferred, do not build: blueprints, multiple progress metaphors (tree only),
stats tab, arc pause, "N times per week" scheduling, video recap, web.

What's done and what's next is in `docs/STATUS.md`. Not obvious from the code:

- **Reconcile.** Arc status (R9/R10) and milestones (R12) are written into Room
  on Today load and app resume (`ArcRepository.reconcile`, idempotent).
  Milestones are dated at the crossing day, never the day the app checked.
- **Navigation.** No `androidx.navigation`: `AppRoute` (Today, CreateArc,
  Recap, DebugMenu) is switched on in `MainActivity`. DebugMenu is debug-only.
- **Today's ViewModel** is one instance per process (`koinViewModel()`), so
  `TodayRoute` calls `refresh()`/`stopObserving()` from a `DisposableEffect`;
  a debug reseed's `clearAllTables()` can't crash a backgrounded Today.
- **Theme** comes from `contract/design/tokens.json`; non-Material tokens via
  `StreakTheme.colors` / `StreakTheme.type`. `ss-title` uses 600, not 650.
- **App-only limits** not in `rules.md`: `task-19-notes.md`, `task-20-report.md`.
- **Open finding (R7, not fixed):** repository writes don't check sealing; with
  `backfill_days = 0`, a Today screen left open across the day boundary can
  write to a sealed date.
