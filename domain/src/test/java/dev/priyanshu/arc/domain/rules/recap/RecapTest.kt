package dev.priyanshu.arc.domain.rules.recap

import dev.priyanshu.arc.domain.model.Arc
import dev.priyanshu.arc.domain.model.ArcStatus
import dev.priyanshu.arc.domain.model.Commitment
import dev.priyanshu.arc.domain.model.CommitmentType
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.domain.model.DayState.COMPLETE
import dev.priyanshu.arc.domain.model.DayState.MISSED
import dev.priyanshu.arc.domain.model.DayState.PARTIAL
import dev.priyanshu.arc.domain.model.DayState.REST
import dev.priyanshu.arc.domain.model.ScheduleType
import dev.priyanshu.arc.domain.model.Strictness
import dev.priyanshu.arc.domain.rules.Resolution
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// R19 additions (recap redesign, piece 2): day states, best streak run,
// season breakdown, failure, and the hardest week's dates inside the period.
//
// recap() is fed a hand-built Resolution (only dayStates, arcStatus and
// failedOnDate are read), so each test exercises R19 alone. R5 and the other
// resolve() rules are covered by the fixtures.
//
// Baseline: a completed arc, Wed 7 Jan – Fri 23 Jan 2026 (17 days), one
// required daily binary commitment, every day complete. ISO weeks:
//   W02 Mon 5 – Sun 11  -> in the arc: 7–11  (5 days)
//   W03 Mon 12 – Sun 18 -> in the arc: 12–18 (7 days)
//   W04 Mon 19 – Sun 25 -> in the arc: 19–23 (5 days)
// Each test changes a few days' states (or the status) from that baseline.
class RecapTest {

    private fun jan(day: Int): LocalDate = LocalDate.of(2026, 1, day)

    private val arc = Arc(
        id = "arc",
        name = "January",
        startDate = jan(7),
        endDate = jan(23),
        status = ArcStatus.ACTIVE,
        strictness = Strictness.STANDARD,
        restTokensPerWeek = 1,
        backfillDays = 1,
        dayBoundaryHour = 4,
    )

    private val daily = Commitment(
        id = "c1",
        name = "Read",
        type = CommitmentType.BINARY,
        isRequired = true,
        scheduleType = ScheduleType.DAILY,
        activeFrom = jan(7),
    )

    /** The baseline with [changes] applied: every arc date is COMPLETE unless listed. */
    private fun recapOf(
        changes: Map<LocalDate, DayState> = emptyMap(),
        status: ArcStatus = ArcStatus.COMPLETED,
        failedOn: LocalDate? = null,
        commitments: List<Commitment> = listOf(daily),
    ): Recap {
        val states = generateSequence(arc.startDate) { it.plusDays(1) }
            .takeWhile { !it.isAfter(arc.endDate) }
            .associateWith { changes[it] ?: COMPLETE }
        val resolution = Resolution(
            effectiveToday = jan(30),
            dayStates = states,
            currentStreak = 0,
            bestStreak = 0,
            restTokensRemaining = emptyMap(),
            completionPct = 0.0,
            arcStatus = status,
            failedOnDate = failedOn,
            sealedDates = emptySet(),
            dayNumber = 17,
            totalDays = 17,
            commitmentStatuses = emptyMap(),
            requiredMilestones = emptyMap(),
        )
        return recap(arc, commitments, days = emptyList(), resolution = resolution)!!
    }

    // --- Day states ---

    @Test
    fun `day states cover every date of a completed arc in date order`() {
        val recap = recapOf(changes = mapOf(jan(10) to MISSED))

        assertEquals((7..23).map { jan(it) }, recap.dayStates.keys.toList())
        assertEquals(MISSED, recap.dayStates[jan(10)])
        assertEquals(COMPLETE, recap.dayStates[jan(23)])
    }

    @Test
    fun `day states of a failed arc stop at the failure date`() {
        // The resolution still has states for 15–23; the recap leaves them out.
        val recap = recapOf(
            changes = mapOf(jan(14) to MISSED, jan(20) to PARTIAL),
            status = ArcStatus.FAILED,
            failedOn = jan(14),
        )

        assertEquals((7..14).map { jan(it) }, recap.dayStates.keys.toList())
    }

    // --- Best streak run ---

    @Test
    fun `best streak run spans the whole arc when every day is complete`() {
        val recap = recapOf()

        assertEquals(17, recap.bestStreak)
        assertEquals(StreakRun(firstDate = jan(7), lastDate = jan(23), restDates = emptyList()), recap.bestStreakRun)
    }

    @Test
    fun `best streak run is the longest run, not the first`() {
        // Runs: 7–8 (2), then 10–23 (14).
        val recap = recapOf(changes = mapOf(jan(9) to MISSED))

        assertEquals(14, recap.bestStreak)
        assertEquals(jan(10), recap.bestStreakRun?.firstDate)
        assertEquals(jan(23), recap.bestStreakRun?.lastDate)
    }

    @Test
    fun `on a tie the earliest run is the best streak run`() {
        // Runs: 7–11 (5), 13–17 (5), 19–23 (5).
        val recap = recapOf(changes = mapOf(jan(12) to MISSED, jan(18) to PARTIAL))

        assertEquals(5, recap.bestStreak)
        assertEquals(jan(7), recap.bestStreakRun?.firstDate)
        assertEquals(jan(11), recap.bestStreakRun?.lastDate)
    }

    @Test
    fun `rest days inside the run are listed and rest days outside it are not`() {
        // Runs: 7–8 (2, rest on 8), then 10–23 (14, rest on 14 and 20).
        val recap = recapOf(
            changes = mapOf(jan(8) to REST, jan(9) to MISSED, jan(14) to REST, jan(20) to REST),
        )

        assertEquals(listOf(jan(14), jan(20)), recap.bestStreakRun?.restDates)
    }

    @Test
    fun `a run can start and end on rest days`() {
        // Runs: 7–8 (2), then 10–23 (14) with rest on both ends.
        val recap = recapOf(changes = mapOf(jan(9) to MISSED, jan(10) to REST, jan(23) to REST))

        assertEquals(StreakRun(jan(10), jan(23), listOf(jan(10), jan(23))), recap.bestStreakRun)
    }

    @Test
    fun `no run when no day is complete or rest`() {
        val recap = recapOf(changes = (7..23).associate { jan(it) to MISSED })

        assertEquals(0, recap.bestStreak)
        assertNull(recap.bestStreakRun)
    }

    @Test
    fun `a failed arc's run ignores days after the failure`() {
        // Period 7–12: run 7–11 (5). The complete days 13–23 come after the failure.
        val recap = recapOf(changes = mapOf(jan(12) to MISSED), status = ArcStatus.FAILED, failedOn = jan(12))

        assertEquals(5, recap.bestStreak)
        assertEquals(StreakRun(jan(7), jan(11), emptyList()), recap.bestStreakRun)
    }

    // --- Season breakdown ---

    @Test
    fun `season counts add up to counted days and rest is counted separately`() {
        // 17 days, 2 rest -> 15 counted: 10 complete + 2 partial + 3 missed.
        val recap = recapOf(
            changes = mapOf(
                jan(8) to PARTIAL, jan(15) to PARTIAL,
                jan(9) to MISSED, jan(16) to MISSED, jan(21) to MISSED,
                jan(12) to REST, jan(19) to REST,
            ),
        )

        assertEquals(SeasonBreakdown(complete = 10, partial = 2, missed = 3, rest = 2), recap.season)
        assertEquals(15, recap.countedDays)
        assertEquals(recap.completeDays, recap.season.complete)
    }

    @Test
    fun `days with no required commitment scheduled are in no season count`() {
        // Weekdays only: the weekends 10, 11, 17, 18 resolve COMPLETE but aren't counted.
        // 17 days - 4 weekend days = 13 counted: 12 complete + 1 missed.
        val weekdays = daily.copy(scheduleType = ScheduleType.WEEKDAYS, scheduleDays = "1,2,3,4,5")
        val recap = recapOf(changes = mapOf(jan(13) to MISSED), commitments = listOf(weekdays))

        assertEquals(SeasonBreakdown(complete = 12, partial = 0, missed = 1, rest = 0), recap.season)
        assertEquals(13, recap.countedDays)
    }

    @Test
    fun `a failed arc's season stops at the failure date`() {
        // Period 7–14 (8 days): 1 rest -> 7 counted: 6 complete + 0 partial + 1 missed.
        // The partial on 20 and rest on 21 are after the failure.
        val recap = recapOf(
            changes = mapOf(jan(9) to REST, jan(14) to MISSED, jan(20) to PARTIAL, jan(21) to REST),
            status = ArcStatus.FAILED,
            failedOn = jan(14),
        )

        assertEquals(SeasonBreakdown(complete = 6, partial = 0, missed = 1, rest = 1), recap.season)
    }

    // --- Failure ---

    @Test
    fun `a completed arc has no failure`() {
        assertNull(recapOf().failure)
    }

    @Test
    fun `a failed arc carries its failure date and a missed state`() {
        val recap = recapOf(changes = mapOf(jan(14) to MISSED), status = ArcStatus.FAILED, failedOn = jan(14))

        assertEquals(Failure(date = jan(14), state = MISSED), recap.failure)
    }

    @Test
    fun `a failed arc carries its failure date and a partial state`() {
        val recap = recapOf(changes = mapOf(jan(14) to PARTIAL), status = ArcStatus.FAILED, failedOn = jan(14))

        assertEquals(Failure(date = jan(14), state = PARTIAL), recap.failure)
    }

    // --- Hardest week, dates inside the period ---

    @Test
    fun `hardest week starting before the arc begins on the arc's start date`() {
        // W02: 3 of 5 (missed 8 and 9). W03 7/7, W04 5/5.
        val week = recapOf(changes = mapOf(jan(8) to MISSED, jan(9) to MISSED)).hardestWeek!!

        assertEquals(jan(5), week.weekStart)
        assertEquals(jan(7), week.firstDateInPeriod)
        assertEquals(jan(11), week.lastDateInPeriod)
    }

    @Test
    fun `hardest week ending after the arc ends on the arc's end date`() {
        // W04: 3 of 5 (missed 20 and 21). W02 5/5, W03 7/7.
        val week = recapOf(changes = mapOf(jan(20) to MISSED, jan(21) to MISSED)).hardestWeek!!

        assertEquals(jan(25), week.weekEnd)
        assertEquals(jan(19), week.firstDateInPeriod)
        assertEquals(jan(23), week.lastDateInPeriod)
    }

    @Test
    fun `hardest week fully inside the arc keeps Monday to Sunday`() {
        // W03: 5 of 7 (missed 13 and 15). W02 5/5, W04 5/5.
        val week = recapOf(changes = mapOf(jan(13) to MISSED, jan(15) to MISSED)).hardestWeek!!

        assertEquals(jan(12), week.firstDateInPeriod)
        assertEquals(jan(18), week.lastDateInPeriod)
    }

    @Test
    fun `a failed arc's hardest week ends on the failure date`() {
        // Period 7–21. W04 in period: 19–21, 2 of 3 (missed 21). W02 5/5, W03 7/7.
        val recap = recapOf(changes = mapOf(jan(21) to MISSED), status = ArcStatus.FAILED, failedOn = jan(21))
        val week = recap.hardestWeek!!

        assertEquals(jan(19), week.firstDateInPeriod)
        assertEquals(jan(21), week.lastDateInPeriod)
    }
}
