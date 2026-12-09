# Task 21 — Recap redesign: report

Branch `task-21-recap-redesign`. (Task 21's other report, `task-21-report.md`,
is the project sync, which shares the number.) There is no brief in
`docs/tasks/`; the plan is the 7 pieces in `docs/STATUS.md`. Designs are in
`docs/design/recap/` (`ffa398f`). PR not open yet: pieces 5–7 are still to come.

- Piece 1, R19 additions to `rules.md`: `dcf96c7` (Priyanshu).
- Piece 2, `:domain` `Recap` gains the new fields: `921091e`.
- Piece 3, `RecapScreenData` gains planned days, strictness, milestone day
  numbers, and null for an unknown arc: `36edc75`.
- Piece 4, UI state (format helpers, card types, `toUiState()`): committed
  with its section below.

## Piece 2 — `Recap` gains the R19 fields

Who wrote what:
- **Priyanshu** wrote the production code in `RulesEngine.kt` and `Recap.kt`.
- **Claude** wrote the tests and fixtures, extended the fixture harness,
  updated the fixture README and two skills, and made two small cleanups in
  `Recap.kt` that Priyanshu asked for (an unused `firstSealedFailure` import,
  spacing in the `hardestWeek(...)` call).

What changed (R19, R11):
- `RulesEngine.kt`: `bestStreakDates()` returns the best run's dates; the
  earliest run wins a tie because only a strictly longer run replaces it.
  `bestStreak()` is now its size, so the two can't disagree. `dayNumber` is
  public, for piece 3's milestone day numbers.
- `Recap.kt`: `Recap` gains `dayStates` (every date of the recap period, in
  date order), `bestStreakRun: StreakRun?` (first date, last date, rest dates
  inside it), `season: SeasonBreakdown` (complete, partial and missed over
  R8's counted set; rest over the whole period) and `failure: Failure?`.
  `HardestWeek` gains `firstDateInPeriod` and `lastDateInPeriod`: the ISO week
  clamped to the arc's start and the period's end.

Fixtures (Priyanshu's decision: the recap fixtures carry every R19 field,
since fixtures are the only check shared with iOS):
- The 7 non-null `recap_*.json` fixtures gain `day_states`, `best_streak_run`,
  `season`, `failure` and the hardest week's `first_date_in_period` /
  `last_date_in_period`. All values were worked out by hand from R5, R9, R11
  and R19.
- New: `recap_best_run_tie_earliest_wins` (two 3-day runs; the earliest, with
  its rest day, wins), `recap_hardest_week_cut_by_start` (arc starts on a
  Wednesday; W02 reads 7–11 Jan, not 5–11), `recap_strict_fails_on_partial`
  (strict arc fails on a partial day; failure state `partial`).
- `RulesEngineFixtureTest` asserts all the new fields. `day_states` and
  `season` are required on a non-null recap; `best_streak_run` and `failure`
  omitted mean "none", like `hardest_week`. It also checks `day_states` order.
- `FixtureExpectKeysTest` checks the new nested keys.
- `contract/fixtures/README.md` documents the new fields.
- Checked that the harness really asserts the new fields: a wrong `rest_dates`
  in one fixture failed the build, then the fixture was restored.

Skills:
- `contract-change`: fixtures change whenever the output of `resolve()` or
  `recap()` changes, and every new rule gets at least one fixture.
- `piece-tests`: its "don't touch fixtures unless resolve() changed" line now
  says the same.

Fixture count: 79 JSON fixtures (76 before this piece). In the Task 21
summary Claude said 77; that counted `contract/fixtures/README.md`. Neither
`STATUS.md` nor `CLAUDE.md` contained a count, so nothing there needed fixing.

## Not fixed / Open items

From the piece 2 review (Priyanshu decides):
1. `Recap.kt` still imports `bestStreak`, now unused.
2. `Recap`'s new fields have defaults; only `RecapViewModelTest` needs them.
   Dropping them would make a forgotten field a compile error.
3. `dayNumber` is public but not used by `:app` yet (piece 3 should use it).
4. `TodayViewModel.PendingMilestone.dayNumber` re-derives R2's day number
   with `ChronoUnit` (from before this task); use the domain function instead.
5. `bestStreakDates` copies the run each time it grows (harmless).
6. `Recap.dayStates` relies on map insertion order for "date order"; worth a
   KDoc line for the Swift port.

## Tests

- `./gradlew :domain:test`: 202 / 202 (177 before). New `RecapTest` (19);
  `RulesEngineFixtureTest` and `FixtureExpectKeysTest` 79 each (3 new fixtures).
- `./gradlew :app:testDebugUnitTest`: 117 / 117. `RecapViewModelTest`'s two
  sample `HardestWeek`s fill in the new fields; no behaviour change.

`RecapTest` covers: day states for completed and failed arcs; the best run
(whole arc, longest beats earliest, tie goes to earliest, rest dates inside
only, rest at both ends, no run at 0, nothing after a failure); the season
(adds up to counted days, unscheduled weekend days in no count, stops at the
failure); failure (none, missed, partial); the hardest week's dates (cut by
the start, cut by the end, full week, cut by the failure date).

Not checked on the emulator by Claude (no UI change in this piece).

## Piece 3 — `RecapScreenData` gains planned days, strictness, day numbers

Who wrote what:
- **Priyanshu** wrote the production change in `ArcRepository.kt`.
- **Claude** wrote the tests and added the new fields to the existing tests'
  hand-built data (nothing else in those tests changed).

What changed (`app/.../data/ArcRepository.kt`, R2, R12, R19):
- `RecapScreenData` gains `plannedDays` (`totalDays(arc)`, R2: the planned
  length, which differs from `recap.daysReached` on a failed arc) and
  `strictness` (for the failed title card).
- `RecapMilestone` gains `dayNumber`, from the domain `dayNumber(arc, date)`
  rather than date arithmetic in `:app`. This uses the now-public `dayNumber`
  (piece 2's open item 3 is settled).
- `getRecapScreenData` returns null for an unknown arc id instead of crashing:
  it checks the arc exists before `observeSnapshot`, which throws on a missing
  arc. `arcName` and the dates now come from the domain `Arc`, and `intention`
  from the snapshot, so the arc row isn't read a second time at the end.
- No change to `resolve()` or `recap()`, so no fixture changes.

### Not fixed / Open items (piece 3 review)

1. (rule, from before this task) `TodayViewModel.PendingMilestone.dayNumber`
   still works out "Day N" with `ChronoUnit`, while the recap now uses the
   domain `dayNumber`. Two definitions of one displayed number in `:app`; use
   the domain function in Today too. Same as piece 2's open item 4.
2. (nit) `getRecapScreenData` reads the arc row twice (the existence check,
   then `observeSnapshot`). Harmless; drop it if `observeSnapshot` ever
   returns a nullable value.
3. (gap) No test for a soft-deleted arc returning null: there's no API to
   soft-delete an arc yet. `observeById` already filters `deleted_at`.

### Tests

- `./gradlew :app:testDebugUnitTest`: 122 / 122 (117 before).
- `./gradlew :domain:test`: not re-run; `:domain` is unchanged since piece 2
  (202 / 202).
- `ArcRepositoryRecapTest`, 5 new (Room round-trip, a 10-day arc starting
  Jan 6 so day numbers differ from day-of-month): unknown arc id returns null;
  a completed arc's planned days (10), strictness, name and dates; a failed
  strict arc's planned days (14) against days reached (4); each milestone's
  date and day number (start 1, p25 3, p50 5, p75 8, final 10); a failed
  arc's final milestone on the failure day (Jan 9, day 4).
- `RecapViewModelTest`: the hand-built `RecapMilestone`s gain `dayNumber`,
  and `RecapScreenData` gains `plannedDays = 10` and `strictness = STANDARD`.

Not checked on the emulator by Claude (no UI change in this piece).

## Piece 4 — UI state: format helpers, card types, `toUiState()`

Who wrote what:
- **Priyanshu** wrote the production code: `RecapFormat.kt` (4a),
  `RecapUiState.kt`, `RecapViewModel.kt` and the temporary card view in
  `RecapScreen.kt` (4b).
- **Claude** wrote the tests: `RecapFormatTest` (4a) and a new
  `RecapViewModelTest` (4b), and removed the `amountText` tests once
  `amountText` gave way to the shared `formatAmount`.

What changed (R2, R8, R9, R11, R12, R19):
- `ui/recap/RecapFormat.kt` (new): `plural`, `dateRange` ("22–28 Dec",
  "1 Dec – 28 Feb", "22 Dec"), `longDate` ("14 January"), `dayName`,
  `durationText` ("41 h 20 min"), `longSchedule` ("Every day", "Weekdays",
  "Weekends", "Mondays, Wednesdays and Fridays"), `joinWithAnd`. Formatters
  are made inside each call, so they read the device locale at call time.
  Amounts use the existing `formatAmount` in `ui/components`.
- `ui/recap/RecapUiState.kt`: the old cards are replaced by one per design:
  `ShowedUp` (01), `Intention` (02), `LongestStreak` (03), `ToughestWeek` (04),
  `WhatYouDid` (05), `AlongTheWay` (06), `WholeSeason` (07), `WhatNext`
  (08/10), `MadeItTo` (09). Display-ready values, kept separate so each card
  can lay them out its own way. Parts: `StripDay`, `TotalRow`, `MilestoneRow`.
- `ui/recap/RecapViewModel.kt`: `toUiState()` builds the cards in design
  order. A failed arc opens with `MadeItTo` instead of `ShowedUp`. Skips:
  a blank intention, no best streak run, no hardest week, and no milestone
  besides START. The streak strip is the run plus the day either side. The
  toughest week runs Monday to Sunday, with null outside the recap period,
  and gets a rest note only when rest days explain the whole gap. The season
  grid runs from the Monday of the first week to the Sunday of the last. No
  recap number is computed here: all come from `recap()` (R19) or the
  repository.
- `ui/recap/RecapScreen.kt`: the view model is keyed by arc id
  (`koinViewModel(key = arcId)`), so a second recap doesn't flash the first
  one's cards. The card view is temporary until pieces 5–6: it prints each
  card's raw values. The old cards' previews are gone with the old cards.
  The pager is still the old `VerticalPager`; piece 5 makes it horizontal.

### Not fixed / Open items (piece 4 review)

1. (copy) `RecapViewModel.kt:114`: the longest streak's range uses short
   months ("14 Jan – 5 Feb"); design 03 shows "14 January – 5 February".
2. (copy) `RecapViewModel.kt:168`: the duration target reads "30 min or more
   on 74 days"; design 05 says "30 minutes or more".
3. (gap) `RecapScreen.kt:95`: the temporary card view shows `toString()` and
   there are no previews. The branch can't merge before piece 6 replaces it.
4. (question) The recap can have 4 cards (nothing optional), but
   `docs/tasks/21-project-sync.md` says the segmented bar has 5–8. One of the
   two needs correcting before piece 5 sizes the bar.
5. (question, for piece 6) Design 09 reads "18 of 19 days complete". `MadeItTo`
   carries both `countedDays` and `dayReached`; with a rest day in a strict
   arc they differ. Decide which one the card divides by.
6. (nit) `RecapScreen.kt:43`: the comment says `koinViewModel()` caches by
   class; it's now keyed by arc id.
7. (nit) `RecapScreen.kt:40`: every recap opened keeps its own view model
   until the activity finishes. Harmless at this size.
8. (nit) `RecapViewModel.kt:204`: the season grid's last date is
   `dayStates.keys.lastOrNull()`, which relies on map order (same as piece 2's
   item 6). `recap.failure?.date ?: endDate` says it directly.
9. (nit) Unused imports: `DateTimeFormatter` in `RecapViewModel.kt`; `Preview`,
   `StreakTheme` and others in `RecapScreen.kt`.

### Tests

- `./gradlew :app:testDebugUnitTest`: 184 / 184 (122 before: the 4 old
  `RecapViewModelTest` tests removed, 47 + 19 new).
- `./gradlew :domain:test`: not re-run; `:domain` is unchanged since piece 2.
- `RecapFormatTest` (19, plain JUnit with the locale pinned to UK): plurals,
  the four date range forms, long date, day name, durations (minutes only,
  whole hours, both, past a day, rounding), schedules (every day, weekdays,
  weekends, other days in week order, weekdays plus Saturday), `joinWithAnd`.
- `RecapViewModelTest` (47, Robolectric because `toUiState()` calls
  `spellOut`, which uses `android.icu`): card order for completed and failed
  arcs, each skip rule, the four-card minimum, and every card's values,
  including the streak strip at both ends of the arc, the rest note (one, two,
  or explaining only part of the gap, and in a week cut by the arc start),
  every kind of total row, milestone order and titles, and the season grid's
  padding and failure cut-off.

Not checked on the emulator by Claude. The screen shows raw card values for
now; Priyanshu can open a recap from the debug menu to check them on a real arc.
