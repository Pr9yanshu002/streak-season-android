# Task 21 — Recap redesign: report

Branch `task-21-recap-redesign`. (Task 21's other report, `task-21-report.md`,
is the project sync, which shares the number.) There is no brief in
`docs/tasks/`; the plan is the 7 pieces in `docs/STATUS.md`. Designs are in
`docs/design/recap/` (`ffa398f`). PR not open yet: the rest of piece 6 and piece 7 are to come.

- Piece 1, R19 additions to `rules.md`: `dcf96c7` (Priyanshu).
- Piece 2, `:domain` `Recap` gains the new fields: `921091e`.
- Piece 3, `RecapScreenData` gains planned days, strictness, milestone day
  numbers, and null for an unknown arc: `36edc75`.
- Piece 4, UI state (format helpers, card types, `toUiState()`): `40a7947`.
- Piece 5, story frame (pager, segmented bar, ×, tap zones): `5e2539e`.
- Piece 6a, title cards 01 and 09: `12c9ed1`, fixes `5538067`.
- Piece 6b, cards 02–04: committed with its section below.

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
4. (settled in piece 5) The recap has 4–8 cards, not 5–8: ShowedUp or
   MadeItTo, WhatYouDid, WholeSeason and WhatNext always show; the other four
   can be skipped. The bar has one segment per card, so 4–8 segments.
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

## Piece 5 — Story frame: pager, segmented bar, ×, tap zones

Who wrote what:
- **Priyanshu** wrote the production code in `RecapScreen.kt`, including
  `tapTarget()`, pulled out of the gesture code so it can be unit-tested
  (Option A, his choice over Compose UI tests).
- **Claude** wrote `TapTargetTest` and, when asked, removed leftovers from the
  first draft: a stray `java.nio.file.Files.size` import, unused imports
  (`VerticalPager`, `Preview`, `StreakTheme`), and a `foundation-layout 1.13.1`
  dependency pinned outside the Compose BOM (`app/build.gradle.kts` and
  `libs.versions.toml` are back to `main`). After the review, Claude added
  the frame preview (item 4), fixed two stale comments (item 8), and, when
  asked, finished items 5 and 6. Priyanshu fixed items 1 and 2.

What changed (`app/.../ui/recap/RecapScreen.kt`, no rule changes):
- `HorizontalPager` replaces the old `VerticalPager`: cards move sideways, by
  swipe or by tap.
- Tap zones: the left third of a card goes back, anywhere else goes forward,
  and nothing happens past either end (`tapTarget`). Buttons inside a card
  keep their own taps.
- A segmented bar above the pager, one segment per card, this card and every
  earlier one filled. It reads "Card N of M" to TalkBack.
- A × button (`ic_close`, "Close recap") calls `onClose`, which `RecapRoute`
  wires to `onBack`, the same as the system back.
- Colours follow the card: 01 (`ShowedUp`) is evergreen with on-evergreen
  content; every other card is frost with ink. The bar and × take the shown
  card's colours. Read from `MaterialTheme.colorScheme` (`primary`,
  `onPrimary`, `background`, `onBackground`, `outlineVariant`), as
  `TodayScreen` does.
- Cards still show their raw values until piece 6.

### Not fixed / Open items (piece 5 review)

1. (bug, fixed by Priyanshu) The status bar gap was added twice: `MainActivity`
   passed the Scaffold's `innerPadding` (which includes the status bar) to
   `RecapRoute`, and `RecapScreen` added `statusBarsPadding()` again. The bar
   sat a status bar's height too low, and a frost strip showed above the
   green card 01. Now `MainActivity` doesn't pass `innerPadding`, so the recap
   draws edge to edge with its own `statusBarsPadding()`, and each card adds
   `navigationBarsPadding()` for the bottom.
2. (gap, fixed by Priyanshu) The status bar icons follow the shown card's
   content colour (light icons on card 01's evergreen in the light theme),
   through `WindowCompat`'s insets controller in a `DisposableEffect`, and the
   previous setting comes back when the card changes or the recap closes.
   Skipped in previews (`view.isInEditMode`).
3. (settled) The recap has 4–8 cards (4 always shown), so the bar has 4–8
   segments. The plan's "5–8" was wrong; no code change.
4. (fixed, Claude) `RecapScreenPreview`, `@PreviewLightDark`: ShowedUp, then
   Intention and ToughestWeek. A static preview shows the green card; the
   frost cards show in interactive mode.
5. (nit, fixed by Claude when asked) The tap gesture is keyed
   `pointerInput(page, cards.size)`, since it reads the card count.
6. (nit, fixed) The cards' top padding was a hand-written 60.dp. Priyanshu
   added `BarTopPadding` (16.dp) and `CloseButtonSize` (44.dp) and used their
   sum for the cards; Claude, when asked, made the bar row's top padding and
   the × button's size use the same two values, so all three move together.
7. (nit, left as is by Priyanshu's choice) Tap zones are left/right by screen position, so they don't flip in a
   right-to-left language. The app is English-only for now.
8. (fixed, Claude) Stale comments: the `LaunchedEffect` comment in
   `RecapRoute` no longer says `koinViewModel()` caches by class (also
   settles piece 4's item 6), and the temporary card view now says "until
   piece 6".

### Tests

- `./gradlew :app:testDebugUnitTest`: 191 / 191 (184 before, 7 new).
- `./gradlew :domain:test`: not re-run; `:domain` is unchanged since piece 2.
- `TapTargetTest` (7, plain JUnit, 300-wide card so the line is at 100): the
  left third goes back (x = 0 and 99.9), exactly 100 goes forward, the right
  side goes forward (150 and the edge, 300), nothing before the first card or
  after the last, the first card still goes forward and the last still goes
  back, and a one-card recap goes nowhere.
- Not tested: the gesture wiring, the bar and the ×. These need Compose UI
  tests, which aren't set up for unit tests.

Not checked on the emulator by Claude. Priyanshu should check: swipe and tap
both ways, the bar's fill, × and system back both return to Today, the bar
sitting just below the status bar with card 01's green behind it (item 1),
the status bar icons switching between card 01 and the others in light and
dark (item 2), and nothing hidden under the navigation bar.

## Piece 6a — Title cards: 01 "You showed up", 09 "You made it to day"

Who wrote what:
- **Priyanshu** wrote the production code: `RecapCards.kt` (new) and the
  changes in `RecapFormat.kt`, `RecapUiState.kt`, `RecapViewModel.kt` and
  `RecapScreen.kt`.
- **Claude** wrote the tests, the review and this section.

What changed (R2, R5, R9, R19; no rule changes, no fixture changes):
- `ui/recap/RecapCards.kt`: `ShowedUpCard` (01) and `MadeItToCard` (09), with
  shared `CardHeader` and `HeroNumber` (168 sp, set locally because no type
  token is that big) and `DaysGrid` (ten discs to a row, one TalkBack item).
  Light and dark previews for both.
- `RecapCard.MadeItTo` gains `days` (one entry per planned day, null = never
  reached) and `daysDescription` (the grid read aloud).
- `RecapFormat.kt`: `daysDescription()` turns the days into runs: "Days 1 to 18
  complete, day 19 missed, days 20 to 30 never reached."
- `RecapScreen.kt`: draws the two real cards; the others still show raw values.
  `RecapRoute`'s `modifier` is now its first parameter.
- Copy differs from design 09 on purpose: "In strict mode, a missed or partly
  done day does", because R9 fails a strict arc on either.
- Card 09 divides by `countedDays`, which settles piece 4's open item 5.

### Not fixed / Open items (piece 6a review)

Items 1 and 2 were fixed after the first 6a commit (`12c9ed1`).

1. (gap, fixed by Claude when asked) Card 09's grid pushed the text under it
   off the card on a long arc, from about 80 days. The grid now gets only the
   free space, and `daysGridLayout` picks the first of 10, 15, 20, 25 or 30
   columns that fits, with smaller discs. A short arc keeps the design's ten
   columns of 22 dp. On a short screen (card under 640 dp) the big number is
   96 dp instead of 168. If no layout fits, the grid is left out: a cut-off
   one could hide the day that ended the arc.
   Still open: at double text size on a 360×640 phone there's no grid and the
   last sentence is cut. The card doesn't scroll, because `RecapScreen.kt`
   plans to render these cards into a fixed-size PNG.
2. (gap, fixed by Claude when asked) `HeroNumber` is sized in dp, so it no
   longer grows with the phone's font size, and it never wraps. Three digits
   fit a 360 dp wide phone.
3. (question) A day with nothing required is `complete` (R5) but not counted
   (R8). On a weekdays-only strict arc the grid and its description show more
   complete days than the "N of M days complete" line below. Both follow the
   rules; decide whether the card should explain it.
4. (nit) `RecapFormat.kt:83`: `daysDescription(emptyList())` returns ".". Can't
   happen, since a recap has at least one day; the test records it.
5. (nit) `RecapViewModel.kt:78`: `days` relies on `dayStates` being in date
   order (same as piece 2's item 6). Worth care in the Swift port, where
   dictionaries have no order.
6. (nit) `RecapScreen.kt:59`: Compose's convention puts `modifier` after the
   required parameters and before the optional ones, so after `onBack`.
7. (nit) `RecapCards.kt`: formatting (`Space.s6,end`, `CardHeader (`, missing
   space before `{`), and no newline at the end of this file or `RecapFormat.kt`.

### Tests

- `./gradlew :app:testDebugUnitTest`: 207 / 207 (191 before, 16 new).
- `./gradlew :domain:test`: not re-run; `:domain` is unchanged since piece 2.
- `RecapFormatTest` (7 new): one run, several runs with nulls at the end
  (design 09's own label), a single day, a single null day, two separate runs
  of the same state, a partial day, an empty list.
- `RecapViewModelTest` (3 new): `MadeItTo.days` has `plannedDays` entries with
  nulls after the failure (5 + 9 = 14), a failure on the last day leaves no
  nulls, a failure on day one leaves 13. The existing "Made it to" test also
  gains the two new fields.
- Not tested: the composables (no Compose UI tests set up), the private
  `failureSentence`, and the "not counted" wording, which a recap's days
  shouldn't reach.

- `DaysGridLayoutTest` (6 new, for the fix to item 1): the design's layout for a
  short arc, the exact-fit boundary, part rows, 90 to 365 days fitting, discs
  narrower than their column, and no grid when nothing fits.

For items 1 and 2, Claude rendered card 09 to images with a temporary
Robolectric test (not kept), light theme only: 30, 120 and 365 days at
390×844; 30 and 120 at 360×640; 120 with larger text. Card 01 was rendered
with three digits at 360×640. These had no status or navigation bar, so a real
phone has a little less room. Not checked on the emulator.
Priyanshu should check both cards in light and dark, a failed arc of 90+ days,
the largest font size, and TalkBack reading the grid as one item.

## Piece 6b — Cards 02 intention, 03 longest streak, 04 toughest week

Who wrote what:
- **Priyanshu** wrote the production code: `RecapCards.kt`, `RecapFormat.kt`,
  `RecapUiState.kt`, `RecapViewModel.kt`, `RecapScreen.kt`.
- **Claude** wrote the tests, the review and this section. Priyanshu also asked
  Claude to fix review items 1–5 and 9 in the production code, a one-off
  exception to `piece-tests`' rule.

What changed (R11, R19; no rule changes, no fixture changes):
- `RecapCards.kt`: `IntentionCard` (02), `LongestStreakCard` (03) and
  `ToughestWeekCard` (04), with shared `DiscGrid` (fixed columns, card 03 only),
  `WeekRow` and `StateLegend`. `DaysGrid` (card 09) is unchanged. Light and
  dark previews for all three.
- `RecapCard.LongestStreak`: `restDates` is replaced by `restNote` (names one
  to three rest days, counts four or more, null for none), and it gains
  `stripDescription`, the strip read aloud.
- `RecapCard.ToughestWeek` gains `weekDescription`, the week read aloud.
- `RecapFormat.kt`: `longDateRange()` ("14 January – 5 February"), used by card
  03, which settles piece 4's open item 1. `stateWords()` is now internal.
- `RecapScreen.kt`: draws the three new cards.

### Not fixed / Open items (piece 6b review)

1. (bug, fixed by Claude when asked) The app didn't compile: `DaysGrid` had been
   replaced by `DiscGrid` while card 09 still used it, two imports were missing,
   and the frame preview had no `weekDescription`.
2. (bug, fixed by Claude when asked) Muted text used `surfaceVariant`, a
   background colour, and was nearly invisible. Now `onSurfaceVariant`.
3. (bug, fixed by Claude when asked) Card 04 didn't draw its week or legend.
4. (bug, fixed by Claude when asked) Card 04 read "3 of 6"; now "3 of 6 days" in
   the title style, with the plural handled.
5. (bug, fixed by Claude when asked) Card 03 showed short dates; now long ones.
6. (gap, backlog) `DiscGrid` doesn't shrink to fit, so a long run pushes card
   03's rest note and legend off the card: roughly from a 90-day run at 390×844,
   sooner on smaller phones (worked out from the sizes, not rendered).
7. (gap, backlog) Card 03's 120 sp number grows with the phone's font size, so a
   three-digit streak can push "days" off the row.
8. (question, backlog) The intention has no length limit, so a very long one
   overflows card 02 even at 24 sp. Should R21 limit it?
9. (gap, fixed by Claude when asked) Cards 02–04 had no previews of their own.
10. (settled) "Kept it going" also shows for a rest day at the start or end of
    the run. Priyanshu keeps the wording: R11 counts rest days in the run.
11. (nit) A one-day streak reads "1 day in a row" to TalkBack, and a strip of
    one date reads "From 5 January to 5 January".
12. (nit) `RecapUiState.kt:57`: the `restNote` comment still shows the old list.
13. (nit) `RecapCards.kt`: unused `AppRoute` import; `LongestStreakCard` and
    `ToughestWeekCard` are public while the other cards are internal.
    `RecapViewModel.kt:114` uses `and` where `&&` is meant.

The second review, after the fixes, found one more:

14. (nit) `RecapCards.kt`, card 04: a week across two months ("29 Dec – 4 Jan")
    probably wraps to two lines at 56 sp. There's room for it; check how it looks.

### Tests

- `./gradlew :app:assembleDebug`: builds.
- `./gradlew :app:testDebugUnitTest`: 219 / 219 (207 before).
- `./gradlew :domain:test`: 202 / 202.
- `RecapFormatTest` (3 new): `longDateRange` for one day, two days in one month,
  and across months (design 03's dates).
- `RecapViewModelTest` (10 new, 1 removed): the rest note for 0, 1, 2, 3 and 4
  rest days (replacing the `restDates` test); the strip description with a day
  on both sides, none before, none after, and with 1 and 2 rest days; the week
  description with rest and partly done days. The week cut by the arc's start
  now also checks "not part of the arc", the full-week test gains
  `weekDescription`, and the strip test expects long dates.
- Not tested: the composables (no Compose UI tests set up).

Not checked on the emulator by Claude, and the previews weren't rendered, only
compiled. Priyanshu should check cards 02–04 in light and dark, and TalkBack
reading the strip and the week as one item each.
