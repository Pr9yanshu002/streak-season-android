# Status

Read this first. Update it at the end of every task or piece.

## Done

All merged to `main`. Briefs in `docs/tasks/`, reports in `docs/implementationSessions/`.

- 01–06 Fixture harness, fixtures, rules engine R1–R11: merged in the first commits
  (`22b6c7c`, `f371261`), no PRs. Notes: `docs/notes.md`.
- 07 Room persistence: merged (`22b6c7c`). Report: `session_1_impl.md`.
- 08 Today screen: merged (`22b6c7c`). Report: `session_2_impl.md`.
- 09 R15/R16 and fixes, 10 entry write race: merged (`22b6c7c`). Report: `session_3_impl.md`.
- 11 Arc creation and empty state: merged (`22b6c7c`). Report: `session_4_impl.md`.
- 12 / 12d Lifecycle and milestones, R12 dates: merged (`f371261`, `3a3d8cd`, `cb14b8e`).
  Report: `session_5_impl.md`. (No briefs for 12a–12c; unclear if they existed.)
- 14 (CI) CI workflow + debug keystore: merged, PR #2. No brief, no report.
- — Git workflow + PR template: merged, PR #1.
- 13 Close-out and cleanup: merged, PR #3. Report: `task-13-report.md`.
- 14 Collapse milestone cards: merged, PR #4. Report: `task-14-report.md`.
- 15 Recap (R19, first version): merged, PR #5. Report: `task-15-report.md`.
- 16 Design system theme: merged, PR #6. Report: `task-16-report.md`.
- 17 Rest day: merged, PR #7. Report: `task-17-report.md`.
- 18 Today redesign: merged, PR #8. Report: `task-18-report.md`.
- 19 Create-arc redesign, pieces 1–8: merged, PR #9 (titled "pieces 1–6a"). No brief.
  Report: `task-19-report.md`, notes: `task-19-notes.md`.
- 19b Create-arc review fixes: merged, PR #10. No brief. Report: `task-19b-report.md`.
- 20 Creation rules into contract (R20, R21): merged, PR #11. Report: `task-20-report.md`.
- 21 Project sync (`STATUS.md`, `CLAUDE.md`, project skills): merged, PR #13.
  Report: `task-21-report.md`.

## In progress

- Recap redesign on branch `task-21-recap-redesign` (not merged): pieces 1–5 and 6a–6b done,
  designs added (`ffa398f`). Report: `task-21-recap-redesign-report.md`.

## Next: recap redesign

Branch `task-21-recap-redesign`. Designs: `docs/design/recap/` (on that branch).
10 cards; 09 replaces 01 and 10 replaces 08 on a failed strict arc.

- [x] 1. R19 additions in `rules.md`: day states over the recap period, best streak
      run, hardest week's first/last dates, season breakdown, failure date and state
      (`dcf96c7`)
- [x] 2. `:domain` `Recap` gains those fields, with tests and recap fixtures
      (6 review nits open, see the report)
- [x] 3. `RecapScreenData` gains `plannedDays`, `strictness`, each milestone's day
      number; null for an unknown arc id instead of crashing
- [x] 4. UI state: format helpers, card types, `toUiState()`, tests
      (review: 2 copy mismatches, 2 questions, nits open; see the report)
- [x] 5. Story frame: pager, segmented bar, ×, tap zones. The recap has 4–8
      cards (4 always shown), so 4–8 segments, not 5–8
      (review items fixed; RTL tap zones left as is)
- [ ] 6. Card composables, light and dark previews
  - [x] 6a. Title cards 01 and 09 (long grids and big numbers fixed; 1 question,
        nits open; see the report)
  - [x] 6b. Cards 02 intention, 03 longest streak, 04 toughest week (nits open; see
        the report)
  - [ ] The other cards: 05–08 and 10 still show raw values
- [ ] 7. Walk-through, review, report, PR

## Backlog (not scheduled)

- B5, B6, B13 from task 19b (`task-19-notes.md`): `isSubmitting` stuck after an
  exception; remix pre-fill overwrites early edits; draft lost on process death.
- Counter step size.
- R7 sealing enforced on writes (Today left open across the day boundary with
  `backfill_days = 0` can write to a sealed date; `task-17-report.md`).
- Greying out − and + at their limits.
- The iOS port.
- Task 19b leftovers: T1–T3 text styles, A1–A9 accessibility; task 19 open item:
  stroke glyphs instead of filled Material icons, raw dp values.
- Task 20 "still in `:app` and looks like a rule": end ≥ start, boundary hour 0–23,
  backfill ≥ 0 with no upper limit, `begin()` not re-checking R20/R21.
- Ended/recap reachable only while stored status is `active` (`task-15-report.md`).
- Today's milestone "Day N" uses `ChronoUnit` in `TodayViewModel`, not the domain
  `dayNumber` the recap uses (`task-21-recap-redesign-report.md`, piece 3).
- Task 18 gaps: display sizes the theme lacks, intention at 18/28 not 20/30, long-arc
  season grid on 08, debug 🐞 button overlapping bottom buttons (debug builds only).
- A type token for the 168 sp title number on recap cards 01 and 09 (`HeroNumber`).
- Recap card 09 at double text size on a very small phone (360×640): last sentence cut.
- Recap card 03, check in the recap walk-through: long streaks (about 90 days and up)
  overflow the card; large font sizes can push "days" off the row (6b review, 6 and 7).
- Contract question: should R21 limit the intention's length? A very long one overflows
  recap card 02 (6b review, 8).

## Last updated

2026-12-14, on `task-21-recap-redesign`, recap piece 6b (`main` at `1c9848d`).
