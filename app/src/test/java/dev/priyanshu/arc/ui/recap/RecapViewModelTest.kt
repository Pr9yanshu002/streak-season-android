package dev.priyanshu.arc.ui.recap

import dev.priyanshu.arc.data.RecapMilestone
import dev.priyanshu.arc.data.RecapScreenData
import dev.priyanshu.arc.domain.model.ArcStatus
import dev.priyanshu.arc.domain.model.Commitment
import dev.priyanshu.arc.domain.model.CommitmentType
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.domain.model.DayState.COMPLETE
import dev.priyanshu.arc.domain.model.DayState.MISSED
import dev.priyanshu.arc.domain.model.DayState.PARTIAL
import dev.priyanshu.arc.domain.model.DayState.REST
import dev.priyanshu.arc.domain.model.MilestoneKind
import dev.priyanshu.arc.domain.model.ScheduleType
import dev.priyanshu.arc.domain.model.Strictness
import dev.priyanshu.arc.domain.rules.recap.CommitmentTotal
import dev.priyanshu.arc.domain.rules.recap.Failure
import dev.priyanshu.arc.domain.rules.recap.HardestWeek
import dev.priyanshu.arc.domain.rules.recap.Recap
import dev.priyanshu.arc.domain.rules.recap.SeasonBreakdown
import dev.priyanshu.arc.domain.rules.recap.StreakRun
import java.time.LocalDate
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Task 21, recap piece 4b: toUiState() maps RecapScreenData into the redesigned
// cards. Tested directly on hand-built data, no Room and no engine, since the
// mapping is presentation over numbers recap() already produced (R19).
//
// Robolectric because toUiState() calls spellOut(), which uses the platform's
// android.icu MessageFormat ("Fourteen days later", "Four checkpoints").
@RunWith(RobolectricTestRunner::class)
class RecapViewModelTest {
    private lateinit var previousLocale: Locale

    // Dates and number grouping follow the phone's language; pin it so
    // "5–18 Jan" and "2,100" are what the tests expect.
    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.UK)
    }

    @After
    fun tearDown() = Locale.setDefault(previousLocale)

    // ---------------------------------------------------------------------
    // Card order and skip rules
    // ---------------------------------------------------------------------

    @Test
    fun `a completed arc with every card shows them in design order`() {
        val data = baseline().copy(
            intention = "Get back in the habit.",
            milestones = listOf(milestone(MilestoneKind.P50, day(11), dayNumber = 7)),
        ).withRecap { copy(hardestWeek = fullWeek(completeDays = 7, countedDays = 7)) }

        assertEquals(
            listOf(
                RecapCard.ShowedUp::class,
                RecapCard.Intention::class,
                RecapCard.LongestStreak::class,
                RecapCard.ToughestWeek::class,
                RecapCard.WhatYouDid::class,
                RecapCard.AlongTheWay::class,
                RecapCard.WholeSeason::class,
                RecapCard.WhatNext::class,
            ),
            data.cardClasses(),
        )
    }

    @Test
    fun `a failed arc opens with Made it to instead of Showed up`() {
        val classes = failedBaseline().cardClasses()

        assertEquals(RecapCard.MadeItTo::class, classes.first())
        assertFalse(RecapCard.ShowedUp::class in classes)
    }

    @Test
    fun `with nothing optional the recap is the four fixed cards`() {
        // No intention, no streak, no qualifying week, only the START milestone.
        val data = baseline().copy(
            milestones = listOf(milestone(MilestoneKind.START, day(5), dayNumber = 1)),
        ).withRecap { copy(bestStreak = 0, bestStreakRun = null) }

        assertEquals(
            listOf(
                RecapCard.ShowedUp::class,
                RecapCard.WhatYouDid::class,
                RecapCard.WholeSeason::class,
                RecapCard.WhatNext::class,
            ),
            data.cardClasses(),
        )
    }

    @Test
    fun `a blank intention skips the Intention card`() {
        assertFalse(baseline().copy(intention = "   ").has<RecapCard.Intention>())
        assertFalse(baseline().copy(intention = null).has<RecapCard.Intention>())
    }

    @Test
    fun `no best streak run skips the Longest streak card`() {
        val data = baseline().withRecap { copy(bestStreak = 0, bestStreakRun = null) }
        assertFalse(data.has<RecapCard.LongestStreak>())
    }

    @Test
    fun `no hardest week skips the Toughest week card`() {
        assertFalse(baseline().has<RecapCard.ToughestWeek>())
    }

    @Test
    fun `only the START milestone skips the Along the way card`() {
        val data = baseline().copy(milestones = listOf(milestone(MilestoneKind.START, day(5), dayNumber = 1)))
        assertFalse(data.has<RecapCard.AlongTheWay>())
    }

    // ---------------------------------------------------------------------
    // 01 Showed up
    // ---------------------------------------------------------------------

    @Test
    fun `Showed up carries the arc name, range and headline numbers`() {
        assertEquals(
            RecapCard.ShowedUp(
                arcName = "January Reset",
                dateRange = "5–18 Jan",
                plannedDays = 14,
                completeDays = 14,
                countedDays = 14,
                hadRestDays = false,
            ),
            baseline().card<RecapCard.ShowedUp>(),
        )
    }

    @Test
    fun `Showed up mentions rest days only when the season had one`() {
        val data = baseline().withRecap { copy(season = SeasonBreakdown(complete = 13, partial = 0, missed = 0, rest = 1)) }
        assertTrue(data.card<RecapCard.ShowedUp>().hadRestDays)
    }

    // ---------------------------------------------------------------------
    // 09 Made it to
    // ---------------------------------------------------------------------

    @Test
    fun `Made it to shows the plan, how far it got and the failure day`() {
        assertEquals(
            RecapCard.MadeItTo(
                arcName = "January Reset",
                strictness = "Strict",
                dateRange = "5–18 Jan",   // the planned range, not the recap period
                plannedDays = 14,
                dayReached = 5,
                completeDays = 4,
                countedDays = 5,
                failureDate = "9 January",
                failureWasMissed = true,
                days = listOf(COMPLETE, COMPLETE, COMPLETE, COMPLETE, MISSED) + List(9) { null }, // 5 + 9 = 14
                daysDescription = "Days 1 to 4 complete, day 5 missed, days 6 to 14 never reached.",
            ),
            failedBaseline().card<RecapCard.MadeItTo>(),
        )
    }

    @Test
    fun `Made it to has one entry per planned day, with nulls after the failure`() {
        val card = failedBaseline().card<RecapCard.MadeItTo>()

        // 14 planned: 5 reached (the failure is the 5th) + 9 never reached.
        assertEquals(14, card.days.size)
        assertEquals(listOf(COMPLETE, COMPLETE, COMPLETE, COMPLETE, MISSED), card.days.take(5))
        assertEquals(List(9) { null }, card.days.drop(5))
    }

    @Test
    fun `a failure on the last planned day leaves no nulls`() {
        // 5–17 Jan complete (13 days), 18 Jan missed: 13 + 1 = 14 planned.
        val data = failedBaseline().withRecap {
            copy(
                daysReached = 14,
                dayStates = states(day(5), day(17)) + (day(18) to MISSED),
                failure = Failure(day(18), MISSED),
            )
        }
        val card = data.card<RecapCard.MadeItTo>()

        assertEquals(List(13) { COMPLETE } + MISSED, card.days)
        assertEquals("Days 1 to 13 complete, day 14 missed.", card.daysDescription)
    }

    @Test
    fun `a failure on day one leaves every later day null`() {
        val data = failedBaseline().withRecap {
            copy(daysReached = 1, dayStates = mapOf(day(5) to MISSED), failure = Failure(day(5), MISSED))
        }
        val card = data.card<RecapCard.MadeItTo>()

        // 1 reached + 13 never reached = 14 planned.
        assertEquals(listOf(MISSED) + List(13) { null }, card.days)
        assertEquals("Day 1 missed, days 2 to 14 never reached.", card.daysDescription)
    }

    @Test
    fun `a failure on a partly done day is not called missed`() {
        val data = failedBaseline().withRecap {
            copy(
                dayStates = dayStates + (day(9) to PARTIAL),
                failure = Failure(day(9), PARTIAL),
            )
        }
        assertFalse(data.card<RecapCard.MadeItTo>().failureWasMissed)
    }

    @Test
    fun `strictness is named in words`() {
        assertEquals("Standard", failedBaseline().copy(strictness = Strictness.STANDARD).card<RecapCard.MadeItTo>().strictness)
        assertEquals("Chill", failedBaseline().copy(strictness = Strictness.CHILL).card<RecapCard.MadeItTo>().strictness)
    }

    @Test
    fun `a failed recap without its failure is a programming error`() {
        val data = failedBaseline().withRecap { copy(failure = null) }
        assertThrows(IllegalArgumentException::class.java) { data.toUiState() }
    }

    // ---------------------------------------------------------------------
    // 02 Intention
    // ---------------------------------------------------------------------

    @Test
    fun `Intention shows the start date, the trimmed text and the days reached spelled out`() {
        val card = baseline().copy(intention = "  Get back in the habit. ").card<RecapCard.Intention>()

        assertEquals(
            RecapCard.Intention(
                writtenOn = "5 January",
                text = "Get back in the habit.",
                daysLater = "Fourteen days later",
            ),
            card,
        )
    }

    @Test
    fun `Intention says one day, not one days`() {
        val data = baseline().copy(intention = "Try.").withRecap { copy(daysReached = 1) }
        assertEquals("One day later", data.card<RecapCard.Intention>().daysLater)
    }

    @Test
    fun `Intention on a failed arc counts the days reached, not the days planned`() {
        val data = failedBaseline().copy(intention = "Try.")
        assertEquals("Five days later", data.card<RecapCard.Intention>().daysLater)
    }

    // ---------------------------------------------------------------------
    // 03 Longest streak
    // ---------------------------------------------------------------------

    @Test
    fun `the streak strip is the run plus the day either side`() {
        // Run 7–10 Jan; 6 Jan missed before it, 11 Jan partial after it.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(6) to MISSED) + (day(11) to PARTIAL),
                bestStreak = 4,
                bestStreakRun = StreakRun(day(7), day(10), restDates = emptyList()),
            )
        }
        val card = data.card<RecapCard.LongestStreak>()

        assertEquals(4, card.days)
        assertEquals("7 January – 10 January", card.dateRange)
        assertEquals(
            listOf(
                StripDay(MISSED, inRun = false),
                StripDay(COMPLETE, inRun = true),
                StripDay(COMPLETE, inRun = true),
                StripDay(COMPLETE, inRun = true),
                StripDay(COMPLETE, inRun = true),
                StripDay(PARTIAL, inRun = false),
            ),
            card.strip,
        )
    }

    @Test
    fun `a run starting on day one has no day before it in the strip`() {
        // Run 5–8 Jan, broken by 9 Jan: 4 in the run + 1 after = 5.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(9) to MISSED),
                bestStreak = 4,
                bestStreakRun = StreakRun(day(5), day(8), restDates = emptyList()),
            )
        }
        val strip = data.card<RecapCard.LongestStreak>().strip

        assertEquals(5, strip.size)
        assertTrue(strip.first().inRun)
        assertEquals(StripDay(MISSED, inRun = false), strip.last())
    }

    @Test
    fun `a run ending on the last day has no day after it in the strip`() {
        // Run 15–18 Jan after a missed 14 Jan: 1 before + 4 in the run = 5.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(14) to MISSED),
                bestStreak = 4,
                bestStreakRun = StreakRun(day(15), day(18), restDates = emptyList()),
            )
        }
        val strip = data.card<RecapCard.LongestStreak>().strip

        assertEquals(5, strip.size)
        assertEquals(StripDay(MISSED, inRun = false), strip.first())
        assertTrue(strip.last().inRun)
    }

    @Test
    fun `a streak without rest days has no rest note`() {
        assertNull(restingOn().card<RecapCard.LongestStreak>().restNote)
    }

    @Test
    fun `one rest day in the streak is named by its date`() {
        assertEquals(
            "A rest day on 8 January kept it going.",
            restingOn(8).card<RecapCard.LongestStreak>().restNote,
        )
    }

    @Test
    fun `two rest days in the streak are named by their dates`() {
        assertEquals(
            "Rest days on 8 January and 12 January kept it going.",
            restingOn(8, 12).card<RecapCard.LongestStreak>().restNote,
        )
    }

    @Test
    fun `three rest days in the streak are still named by their dates`() {
        assertEquals(
            "Rest days on 8 January, 12 January and 15 January kept it going.",
            restingOn(8, 12, 15).card<RecapCard.LongestStreak>().restNote,
        )
    }

    @Test
    fun `four rest days in the streak are counted, not named`() {
        assertEquals(
            "Four rest days kept it going.",
            restingOn(8, 10, 12, 15).card<RecapCard.LongestStreak>().restNote,
        )
    }

    @Test
    fun `the strip description names the day before the run and the day after it`() {
        // Run 7–10 Jan (4 days); 6 Jan missed before it, 11 Jan partial after it.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(6) to MISSED) + (day(11) to PARTIAL),
                bestStreak = 4,
                bestStreakRun = StreakRun(day(7), day(10), restDates = emptyList()),
            )
        }
        assertEquals(
            "From 6 January to 11 January: a missed day, then 4 days in a row, then a partly done day.",
            data.card<RecapCard.LongestStreak>().stripDescription,
        )
    }

    @Test
    fun `the strip description of a run from day one starts with the run`() {
        // Run 5–8 Jan (4 days), broken by 9 Jan. No 4 Jan: the arc starts on the 5th.
        assertEquals(
            "From 5 January to 9 January: 4 days in a row, then a missed day.",
            failedBaseline().card<RecapCard.LongestStreak>().stripDescription,
        )
    }

    @Test
    fun `the strip description of a run to the last day ends with the run`() {
        // Run 15–18 Jan (4 days) after a missed 14 Jan; the arc ends on the 18th.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(14) to MISSED),
                bestStreak = 4,
                bestStreakRun = StreakRun(day(15), day(18), restDates = emptyList()),
            )
        }
        assertEquals(
            "From 14 January to 18 January: a missed day, then 4 days in a row.",
            data.card<RecapCard.LongestStreak>().stripDescription,
        )
    }

    @Test
    fun `the strip description counts the rest days inside the run`() {
        // The whole arc is one run: 14 days, rest days included (R11).
        assertEquals(
            "From 5 January to 18 January: 14 days in a row, 1 rest day among them.",
            restingOn(8).card<RecapCard.LongestStreak>().stripDescription,
        )
        assertEquals(
            "From 5 January to 18 January: 14 days in a row, 2 rest days among them.",
            restingOn(8, 12).card<RecapCard.LongestStreak>().stripDescription,
        )
    }

    // ---------------------------------------------------------------------
    // 04 Toughest week
    // ---------------------------------------------------------------------

    @Test
    fun `Toughest week shows the week Monday to Sunday with its counts`() {
        // Week 12–18 Jan; Mon and Tue missed: 5 complete of 7 counted.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(12) to MISSED) + (day(13) to MISSED),
                hardestWeek = fullWeek(completeDays = 5, countedDays = 7),
            )
        }

        assertEquals(
            RecapCard.ToughestWeek(
                dateRange = "12–18 Jan",
                completeDays = 5,
                countedDays = 7,
                week = listOf(MISSED, MISSED, COMPLETE, COMPLETE, COMPLETE, COMPLETE, COMPLETE),
                restNote = null,   // no rest days
                weekDescription = "Monday missed, Tuesday missed, Wednesday complete, Thursday complete, " +
                    "Friday complete, Saturday complete, Sunday complete.",
            ),
            data.card<RecapCard.ToughestWeek>(),
        )
    }

    @Test
    fun `one rest day that explains the gap gets a note`() {
        // Thursday 15 Jan rested: 7 days - 1 rest = 6 counted.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(12) to MISSED) + (day(15) to REST),
                hardestWeek = fullWeek(completeDays = 5, countedDays = 6),
            )
        }
        assertEquals(
            "Thursday was a rest day, so the week counts six days, not seven.",
            data.card<RecapCard.ToughestWeek>().restNote,
        )
    }

    @Test
    fun `two rest days are named together with were`() {
        // Sat 17 and Sun 18 rested: 7 - 2 = 5 counted.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(12) to MISSED) + (day(17) to REST) + (day(18) to REST),
                hardestWeek = fullWeek(completeDays = 4, countedDays = 5),
            )
        }
        assertEquals(
            "Saturday and Sunday were rest days, so the week counts five days, not seven.",
            data.card<RecapCard.ToughestWeek>().restNote,
        )
    }

    @Test
    fun `no rest note when something besides rest also dropped a day`() {
        // 1 rest day, but only 5 counted (7 - 1 = 6 would be rest alone), so
        // another day dropped out (R8) and the note would be wrong.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(12) to MISSED) + (day(15) to REST),
                hardestWeek = fullWeek(completeDays = 4, countedDays = 5),
            )
        }
        assertNull(data.card<RecapCard.ToughestWeek>().restNote)
    }

    @Test
    fun `a week cut by the arc start shows the missing days as null and its range from the first day in the arc`() {
        // Arc starts Wednesday 7 Jan; the week of 5 Jan has 5 days in the arc.
        val data = startingWednesday().withRecap {
            copy(
                dayStates = dayStates + (day(8) to MISSED),
                hardestWeek = HardestWeek(
                    weekKey = "2026-W02",
                    weekStart = day(5),
                    weekEnd = day(11),
                    completeDays = 4,
                    countedDays = 5,
                    firstDateInPeriod = day(7),
                    lastDateInPeriod = day(11),
                ),
            )
        }
        val card = data.card<RecapCard.ToughestWeek>()

        assertEquals("7–11 Jan", card.dateRange)
        assertEquals(listOf(null, null, COMPLETE, MISSED, COMPLETE, COMPLETE, COMPLETE), card.week)
        assertEquals(
            "Monday not part of the arc, Tuesday not part of the arc, Wednesday complete, Thursday missed, " +
                "Friday complete, Saturday complete, Sunday complete.",
            card.weekDescription,
        )
    }

    @Test
    fun `the week description names rest and partly done days`() {
        // Week 12–18 Jan: Thu rested, Sun partial, the other 5 complete: 5 of 6 counted.
        val data = baseline().withRecap {
            copy(
                dayStates = dayStates + (day(15) to REST) + (day(18) to PARTIAL),
                hardestWeek = fullWeek(completeDays = 5, countedDays = 6),
            )
        }
        assertEquals(
            "Monday complete, Tuesday complete, Wednesday complete, Thursday rest, " +
                "Friday complete, Saturday complete, Sunday partly done.",
            data.card<RecapCard.ToughestWeek>().weekDescription,
        )
    }

    @Test
    fun `the rest note compares against the days in the arc, not seven`() {
        // Arc starts Wed 7 Jan: 5 days of the week in the arc, Friday rested, 5 - 1 = 4.
        val data = startingWednesday().withRecap {
            copy(
                dayStates = dayStates + (day(8) to MISSED) + (day(9) to REST),
                hardestWeek = HardestWeek("2026-W02", day(5), day(11), 3, 4, day(7), day(11)),
            )
        }
        assertEquals(
            "Friday was a rest day, so the week counts four days, not five.",
            data.card<RecapCard.ToughestWeek>().restNote,
        )
    }

    // ---------------------------------------------------------------------
    // 05 What you did
    // ---------------------------------------------------------------------

    @Test
    fun `What you did carries the days reached and a binary row`() {
        assertEquals(
            RecapCard.WhatYouDid(
                daysReached = 14,
                rows = listOf(TotalRow(name = "Gym", isBonus = false, amount = "14 days", detail = "Every day")),
            ),
            baseline().card<RecapCard.WhatYouDid>(),
        )
    }

    @Test
    fun `a binary row on set days names them in week order`() {
        val data = baseline().copy(
            commitments = listOf(gym.copy(scheduleType = ScheduleType.WEEKDAYS, scheduleDays = "5,1,3")),
        )
        assertEquals("Mondays, Wednesdays and Fridays", data.onlyRow().detail)
    }

    @Test
    fun `a commitment that isn't required is a bonus row`() {
        val data = baseline().copy(commitments = listOf(gym.copy(isRequired = false)))
        assertTrue(data.onlyRow().isBonus)
    }

    @Test
    fun `a counter row shows the total and the target with its unit`() {
        val data = withOnly(
            pushups,
            CommitmentTotal.Measured("c-pushups", total = 2100.0, daysTargetMet = 12),
        )
        assertEquals(
            TotalRow("Push-ups", isBonus = false, amount = "2,100 reps", detail = "50 reps target met on 12 days"),
            data.onlyRow(),
        )
    }

    @Test
    fun `a counter without a unit has no trailing space`() {
        val data = withOnly(
            pushups.copy(unit = "  "),
            CommitmentTotal.Measured("c-pushups", total = 2100.0, daysTargetMet = 12),
        )
        val row = data.onlyRow()
        assertEquals("2,100", row.amount)
        assertEquals("50 target met on 12 days", row.detail)
    }

    @Test
    fun `a counter without a target only says how many days it was met`() {
        val data = withOnly(
            pushups.copy(targetValue = null),
            CommitmentTotal.Measured("c-pushups", total = 2100.0, daysTargetMet = 12),
        )
        assertEquals("Target met on 12 days", data.onlyRow().detail)
    }

    @Test
    fun `a duration row shows minutes as hours and minutes`() {
        // 2480 min = 41 × 60 + 20.
        val reading = Commitment(
            id = "c-read",
            name = "Reading",
            type = CommitmentType.DURATION,
            targetValue = 30.0,
            unit = "min",
            isRequired = true,
            scheduleType = ScheduleType.DAILY,
            activeFrom = day(5),
        )
        val data = withOnly(reading, CommitmentTotal.Measured("c-read", total = 2480.0, daysTargetMet = 1))
        assertEquals(
            TotalRow("Reading", isBonus = false, amount = "41 h 20 min", detail = "30 min or more on 1 day"),
            data.onlyRow(),
        )
    }

    @Test
    fun `a log row shows the first and last reading`() {
        val data = withOnly(weight, CommitmentTotal.Log("c-weight", first = 78.4, last = 76.0, daysRecorded = 9))
        assertEquals(
            TotalRow(
                "Weight",
                isBonus = false,
                amount = "78.4 → 76 kg",
                detail = "Logged on 9 days · first and last reading",
            ),
            data.onlyRow(),
        )
    }

    @Test
    fun `a log with no readings says so`() {
        val data = withOnly(weight, CommitmentTotal.Log("c-weight", first = null, last = null, daysRecorded = 0))
        assertEquals(
            TotalRow("Weight", isBonus = false, amount = "No readings", detail = "Never logged"),
            data.onlyRow(),
        )
    }

    @Test
    fun `rows follow the totals order and drop a total with no matching commitment`() {
        val data = baseline().copy(commitments = listOf(gym, weight)).withRecap {
            copy(
                commitmentTotals = listOf(
                    CommitmentTotal.Log("c-weight", first = 78.0, last = 77.0, daysRecorded = 2),
                    CommitmentTotal.Binary("c-gone", daysDone = 3),
                    CommitmentTotal.Binary("c-gym", daysDone = 14),
                ),
            )
        }
        assertEquals(listOf("Weight", "Gym"), data.card<RecapCard.WhatYouDid>().rows.map { it.name })
    }

    // ---------------------------------------------------------------------
    // 06 Along the way
    // ---------------------------------------------------------------------

    @Test
    fun `Along the way leaves out START and lists the rest in date order`() {
        val data = baseline().copy(
            milestones = listOf(
                milestone(MilestoneKind.P75, day(15), dayNumber = 11),
                milestone(MilestoneKind.START, day(5), dayNumber = 1),
                milestone(MilestoneKind.FINAL, day(18), dayNumber = 14),
                milestone(MilestoneKind.P25, day(8), dayNumber = 4),
                milestone(MilestoneKind.P50, day(11), dayNumber = 7),
            ),
        )
        val card = data.card<RecapCard.AlongTheWay>()

        assertEquals("Four checkpoints", card.checkpoints)
        assertEquals(
            listOf("A quarter of the way there", "Halfway there", "Three quarters there", "Finished"),
            card.rows.map { it.title },
        )
    }

    @Test
    fun `one checkpoint is singular`() {
        val data = baseline().copy(milestones = listOf(milestone(MilestoneKind.P50, day(11), dayNumber = 7)))
        assertEquals("One checkpoint", data.card<RecapCard.AlongTheWay>().checkpoints)
    }

    @Test
    fun `the final milestone of a failed arc is called Arc ended`() {
        val data = failedBaseline().copy(milestones = listOf(milestone(MilestoneKind.FINAL, day(9), dayNumber = 5)))
        assertEquals("Arc ended", data.card<RecapCard.AlongTheWay>().rows.single().title)
    }

    @Test
    fun `a milestone row carries its day number, long date and reflection`() {
        val data = baseline().copy(
            milestones = listOf(milestone(MilestoneKind.P50, day(11), dayNumber = 7, reflection = "Felt good.")),
        )
        assertEquals(
            MilestoneRow(title = "Halfway there", dayNumber = 7, date = "11 January", reflection = "Felt good."),
            data.card<RecapCard.AlongTheWay>().rows.single(),
        )
    }

    @Test
    fun `a blank reflection becomes no reflection`() {
        val data = baseline().copy(
            milestones = listOf(milestone(MilestoneKind.P50, day(11), dayNumber = 7, reflection = "  ")),
        )
        assertNull(data.card<RecapCard.AlongTheWay>().rows.single().reflection)
    }

    // ---------------------------------------------------------------------
    // 07 Whole season
    // ---------------------------------------------------------------------

    @Test
    fun `Whole season rounds the percentage and passes the counts and breakdown through`() {
        // 12 of 14: 0.857… → 86.
        val breakdown = SeasonBreakdown(complete = 12, partial = 1, missed = 1, rest = 0)
        val data = baseline().withRecap {
            copy(completeDays = 12, countedDays = 14, completionPct = 12.0 / 14, season = breakdown)
        }
        val card = data.card<RecapCard.WholeSeason>()

        assertEquals(86, card.percent)
        assertEquals(12, card.completeDays)
        assertEquals(14, card.countedDays)
        assertEquals(breakdown, card.breakdown)
    }

    @Test
    fun `an arc from Monday to Sunday fills whole weeks`() {
        val weeks = baseline().card<RecapCard.WholeSeason>().weeks
        assertEquals(listOf(List(7) { COMPLETE }, List(7) { COMPLETE }), weeks)
    }

    @Test
    fun `weeks are padded with null before the start and after the end`() {
        // Arc Wed 7 Jan – Tue 13 Jan: row 1 is Mon 5..Sun 11, row 2 is Mon 12..Sun 18.
        val data = startingWednesday(end = day(13))
        assertEquals(
            listOf(
                listOf(null, null, COMPLETE, COMPLETE, COMPLETE, COMPLETE, COMPLETE),
                listOf(COMPLETE, COMPLETE, null, null, null, null, null),
            ),
            data.card<RecapCard.WholeSeason>().weeks,
        )
    }

    @Test
    fun `a failed arc's season stops at the week of the failure`() {
        // Failed Fri 9 Jan: one row, Sat and Sun after the failure are null.
        assertEquals(
            listOf(listOf(COMPLETE, COMPLETE, COMPLETE, COMPLETE, MISSED, null, null)),
            failedBaseline().card<RecapCard.WholeSeason>().weeks,
        )
    }

    // ---------------------------------------------------------------------
    // 08 / 10 What next
    // ---------------------------------------------------------------------

    @Test
    fun `What next for a completed arc`() {
        assertEquals(
            RecapCard.WhatNext(arcName = "January Reset", failed = false, daysReached = 14),
            baseline().card<RecapCard.WhatNext>(),
        )
    }

    @Test
    fun `What next for a failed arc`() {
        assertEquals(
            RecapCard.WhatNext(arcName = "January Reset", failed = true, daysReached = 5),
            failedBaseline().card<RecapCard.WhatNext>(),
        )
    }

    // ---------------------------------------------------------------------
    // Baseline and helpers
    // ---------------------------------------------------------------------

    // January 2026: the 5th is a Monday, the 18th a Sunday.
    private fun day(dayOfMonth: Int): LocalDate = LocalDate.of(2026, 1, dayOfMonth)

    // Every date from first to last, in date order, all in one state.
    private fun states(first: LocalDate, last: LocalDate, state: DayState = COMPLETE): Map<LocalDate, DayState> {
        val map = LinkedHashMap<LocalDate, DayState>()
        var date = first
        while (!date.isAfter(last)) {
            map[date] = state
            date = date.plusDays(1)
        }
        return map
    }

    private val gym = Commitment(
        id = "c-gym",
        name = "Gym",
        type = CommitmentType.BINARY,
        isRequired = true,
        scheduleType = ScheduleType.DAILY,
        activeFrom = day(5),
    )

    private val pushups = Commitment(
        id = "c-pushups",
        name = "Push-ups",
        type = CommitmentType.COUNTER,
        targetValue = 50.0,
        unit = "reps",
        isRequired = true,
        scheduleType = ScheduleType.DAILY,
        activeFrom = day(5),
    )

    private val weight = Commitment(
        id = "c-weight",
        name = "Weight",
        type = CommitmentType.LOG,
        unit = "kg",
        isRequired = true,
        scheduleType = ScheduleType.DAILY,
        activeFrom = day(5),
    )

    // A completed two-week arc, Mon 5 – Sun 18 Jan, every day complete:
    // 14 of 14, one 14-day streak, no hardest week, no intention, no milestones.
    private fun baseline() = RecapScreenData(
        recap = Recap(
            status = ArcStatus.COMPLETED,
            completeDays = 14,
            countedDays = 14,
            completionPct = 1.0,
            daysReached = 14,
            bestStreak = 14,
            hardestWeek = null,
            commitmentTotals = listOf(CommitmentTotal.Binary("c-gym", daysDone = 14)),
            dayStates = states(day(5), day(18)),
            bestStreakRun = StreakRun(day(5), day(18), restDates = emptyList()),
            season = SeasonBreakdown(complete = 14, partial = 0, missed = 0, rest = 0),
            failure = null,
        ),
        arcName = "January Reset",
        startDate = day(5),
        endDate = day(18),
        plannedDays = 14,
        strictness = Strictness.STANDARD,
        intention = null,
        commitments = listOf(gym),
        milestones = emptyList(),
    )

    // The same arc, Strict, failed on Fri 9 Jan (day 5) by a missed day:
    // 4 complete of 5 counted, streak 5–8 Jan.
    private fun failedBaseline() = baseline().copy(strictness = Strictness.STRICT).withRecap {
        copy(
            status = ArcStatus.FAILED,
            completeDays = 4,
            countedDays = 5,
            completionPct = 0.8,
            daysReached = 5,
            bestStreak = 4,
            commitmentTotals = listOf(CommitmentTotal.Binary("c-gym", daysDone = 4)),
            dayStates = states(day(5), day(8)) + (day(9) to MISSED),
            bestStreakRun = StreakRun(day(5), day(8), restDates = emptyList()),
            season = SeasonBreakdown(complete = 4, partial = 0, missed = 1, rest = 0),
            failure = Failure(day(9), MISSED),
        )
    }

    // A completed arc starting Wed 7 Jan instead of Monday, every day complete.
    private fun startingWednesday(end: LocalDate = day(18)): RecapScreenData {
        val days = states(day(7), end).size
        return baseline().copy(startDate = day(7), endDate = end, plannedDays = days).withRecap {
            copy(
                completeDays = days,
                countedDays = days,
                daysReached = days,
                bestStreak = days,
                dayStates = states(day(7), end),
                bestStreakRun = StreakRun(day(7), end, restDates = emptyList()),
            )
        }
    }

    // The baseline with these January dates rested. Rest days keep a streak
    // going (R11), so the whole arc is still one 14-day run.
    private fun restingOn(vararg daysOfMonth: Int) = baseline().withRecap {
        val dates = daysOfMonth.map { day(it) }
        copy(
            dayStates = dayStates + dates.associateWith { REST },
            bestStreakRun = StreakRun(day(5), day(18), restDates = dates),
        )
    }

    // The week of Mon 12 – Sun 18 Jan, wholly inside the baseline arc.
    private fun fullWeek(completeDays: Int, countedDays: Int) = HardestWeek(
        weekKey = "2026-W03",
        weekStart = day(12),
        weekEnd = day(18),
        completeDays = completeDays,
        countedDays = countedDays,
        firstDateInPeriod = day(12),
        lastDateInPeriod = day(18),
    )

    private fun milestone(kind: MilestoneKind, date: LocalDate, dayNumber: Int, reflection: String? = null) =
        RecapMilestone(kind = kind, date = date, dayNumber = dayNumber, reflection = reflection)

    private fun RecapScreenData.withRecap(change: Recap.() -> Recap) = copy(recap = recap.change())

    // The baseline with one commitment and its one total.
    private fun withOnly(commitment: Commitment, total: CommitmentTotal) =
        baseline().copy(commitments = listOf(commitment)).withRecap { copy(commitmentTotals = listOf(total)) }

    private fun RecapScreenData.cardClasses() = toUiState().cards.map { it::class }

    private inline fun <reified T : RecapCard> RecapScreenData.card(): T =
        toUiState().cards.filterIsInstance<T>().single()

    private inline fun <reified T : RecapCard> RecapScreenData.has(): Boolean =
        toUiState().cards.any { it is T }

    private fun RecapScreenData.onlyRow(): TotalRow = card<RecapCard.WhatYouDid>().rows.single()
}
