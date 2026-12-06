---
name: contract-change
description: Use for any change to behaviour covered by contract/rules.md — adding or amending a rule, or changing what the rules engine computes (day states, streaks, rest tokens, milestones, recap, validation). Use it before touching rules.md, :domain rule code, or :app code that depends on a rule.
---

# Contract change

The contract (`contract/rules.md`, `contract/schema.sql`) is the source of truth.
Never invent a rule: if behaviour is unspecified, stop and ask Priyanshu.

## Order — stop after each part for review

1. **`rules.md`.** Write the rule text first. Show the diff. **Stop.**
2. **`:domain`.** Engine/validation code and its tests. Remember `domain/rules/`
   is Priyanshu's to write unless he says otherwise (see `CLAUDE.md`). **Stop.**
3. **`:app`.** Only wiring and display. **Stop.**

Commit each part separately, message starting `Task NN:`.

## Checks

- **Numbering.** A new rule takes the next number after the highest in
  `rules.md`. Never renumber, never reuse a number. Amendments stay under
  their rule's number.
- **References.** Name the rule (`R19`) in code comments and commit messages.
- **Fixtures** (`contract/fixtures/`) are the only check shared with iOS.
  - They change whenever the output of `resolve()` or `recap()` changes: new
    fields go into the existing fixtures that cover that output, and the
    harness asserts them.
  - Every new rule gets at least one fixture.
  - Write them by hand from the rule text, not from the code's output. Write
    the arithmetic in the fixture's `note`.
  - Check `FixtureExpectKeysTest` covers any new (nested) keys, and update
    `contract/fixtures/README.md`.
  - Every fixture must pass against the current code. If one doesn't, stop
    and report; don't change production code to make it pass.
- **No rule logic left in `:app`.** If `:app` decides a rule outcome (a count,
  a date range, a limit), move it into `:domain` and call it. App-only limits
  that aren't rules must be listed in the task's notes/report.
- `:domain` still reads no clock and imports nothing from Android.
- `resolve()` stays a synchronous function over in-memory lists.
- Run `./gradlew :domain:test` and `./gradlew :app:testDebugUnitTest`; report
  the counts.
- Finish with the `task-report` skill.
