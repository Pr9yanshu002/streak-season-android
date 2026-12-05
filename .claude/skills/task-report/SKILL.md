---
name: task-report
description: Use at the end of a task or a piece of a task (before opening the PR, or when Priyanshu says a piece is done) to write docs/implementationSessions/task-NN-report.md and update docs/STATUS.md.
---

# Task report

## 1. Write `docs/implementationSessions/task-NN-report.md`

If the file exists (a later piece of the same task), add a section; don't
rewrite earlier ones. Match the existing reports (`task-17-report.md`,
`task-20-report.md` are good models). Sections:

```markdown
# Task NN — <title>: report

Branch `task-NN-<slug>`. Which parts/pieces this covers, and commit hashes per
part. PR state (open, not open yet and why).

Who wrote what (Priyanshu / Claude), if both did.
Choices Claude made where the brief left a gap, and whether Priyanshu agreed.

## Part N — <name>        (one section per part or piece)
What was built or changed, by file. Decisions. Rule references (R-numbers).
Exact text added to rules.md, if any.

## Not fixed / Open items
Findings left open, with IDs if a review produced them.

## Tests
- `./gradlew :domain:test`: X / X.
- `./gradlew :app:testDebugUnitTest`: Y / Y.
New or changed tests, by class.

Emulator: what was checked, or "Not checked on the emulator by Claude." and
what Priyanshu needs to check.
```

Plain language. Facts only: don't claim something was checked if it wasn't.

## 2. Update `docs/STATUS.md`

- Move the task/piece between Done / In progress / Next; tick its checkbox.
- Done lines: number, title, merged or not (branch if not), report file.
- Add new open items to Backlog; remove ones this task fixed.
- Update **Last updated**: today's date and the commit.
- Keep it to about 80 lines.

## 3. Commit

Commit both with the task's other changes, message `Task NN: ...`, before the PR.
