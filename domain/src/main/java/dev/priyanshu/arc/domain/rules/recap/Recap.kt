package dev.priyanshu.arc.domain.rules.recap

import dev.priyanshu.arc.domain.model.Arc
import dev.priyanshu.arc.domain.model.ArcStatus
import dev.priyanshu.arc.domain.model.Commitment
import dev.priyanshu.arc.domain.model.CommitmentType
import dev.priyanshu.arc.domain.model.Day
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.domain.model.Entry
import dev.priyanshu.arc.domain.rules.Resolution
import dev.priyanshu.arc.domain.rules.bestStreak
import dev.priyanshu.arc.domain.rules.bestStreakDates
import dev.priyanshu.arc.domain.rules.completionPct
import dev.priyanshu.arc.domain.rules.countedDates
import dev.priyanshu.arc.domain.rules.dayNumber
import dev.priyanshu.arc.domain.rules.elapsedDates
import dev.priyanshu.arc.domain.rules.isScheduled
import dev.priyanshu.arc.domain.rules.isSatisfied
import dev.priyanshu.arc.domain.rules.isoWeekKey
import java.time.LocalDate
import java.time.temporal.ChronoField

// R19 — recap statistics. A separate pure function over the same inputs as
// resolve() plus the Resolution it produced; kept in its own file (and package)
// rather than in RulesEngine.kt because it is not part of resolve() and the
// engine file was already large. It reaches back into the engine's internal
// R8/R11 helpers (same module, so `internal` is visible) — it never redefines
// "which days count".

data class Recap(
    val status: ArcStatus,          // COMPLETED or FAILED (recap exists only for these)
    val completeDays: Int,          // headline numerator — R8 complete days in the recap period
    val countedDays: Int,           // headline denominator — R8 counted set in the recap period
    val completionPct: Double,      // the SAME ratio, R8-rounded — "two views of one ratio"
    // recap-period length: totalDays if completed, dayNumber at failedOnDate if
    // failed ("made it to day 19").
    val daysReached: Int,
    val bestStreak: Int,            // R11 best streak, restricted to the recap period
    val hardestWeek: HardestWeek?,  // null if no week has >= 3 counted days
    val commitmentTotals: List<CommitmentTotal>,  // one per input commitment, input order
    // R19 additions. The defaults are only so hand-built Recaps in tests keep
    // compiling; recap() always fills every one.
    val dayStates: Map<LocalDate, DayState> = emptyMap(),  // every date in the recap period, date order
    val bestStreakRun: StreakRun? = null,                  // null when bestStreak is 0
    val season: SeasonBreakdown = SeasonBreakdown(complete = 0, partial = 0, missed = 0, rest = 0),
    val failure: Failure? = null,                          // failed arcs only
)

data class HardestWeek(
    val weekKey: String,            // R6 ISO week key, e.g. "2026-W03"
    val weekStart: LocalDate,       // Monday of that ISO week
    val weekEnd: LocalDate,         // Sunday of that ISO week — the recap card shows this range
    val completeDays: Int,
    val countedDays: Int,
    // The part of the week inside the recap period — what the card shows (R19).
    val firstDateInPeriod: LocalDate,
    val lastDateInPeriod: LocalDate,
)

// R19 — the best streak's run: the dates the card prints, and the rest days that kept it going.
data class StreakRun(
    val firstDate: LocalDate,
    val lastDate: LocalDate,
    val restDates: List<LocalDate>,
)

// R19 — complete + partial + missed always equals Recap.countedDays; rest is counted separately.
data class SeasonBreakdown(
    val complete: Int,
    val partial: Int,
    val missed: Int,
    val rest: Int,
)

// R19 — the day a strict arc failed, and whether it was missed or partly done (R9 fails on both).
data class Failure(
    val date: LocalDate,
    val state: DayState,
)

sealed interface CommitmentTotal {
    val commitmentId: String

    data class Binary(
        override val commitmentId: String,
        val daysDone: Int,
    ) : CommitmentTotal

    // counter + duration: identical stat, so one type. Unit/formatting is the UI's job.
    data class Measured(
        override val commitmentId: String,
        val total: Double,
        val daysTargetMet: Int,
    ) : CommitmentTotal

    data class Log(
        override val commitmentId: String,
        val first: Double?,         // by date; null if nothing recorded in the period
        val last: Double?,
        val daysRecorded: Int,
    ) : CommitmentTotal
}

/**
 * R19 — recap statistics for an arc that has ended. Returns null unless the arc
 * is `completed` or `failed`.
 *
 * Takes the [resolution] rather than recomputing day states: R19 is defined in
 * terms of R8 (the counted set) and R11 (best streak), so it consumes their
 * output instead of re-deriving "which days count" a second time — the drift
 * this project exists to avoid.
 *
 * Every statistic is over the recap period: `start_date` through `end_date` for
 * a completed arc, or through `failed_on_date` for a failed one. That
 * restriction is achieved purely by passing the period's last day as the cutoff
 * to the existing R8/R11 helpers — they cap at whatever as-of date they are
 * given (see [elapsedDates]) — so days logged after a failure are never
 * produced and so never counted.
 */
fun recap(
    arc: Arc,
    commitments: List<Commitment>,
    days: List<Day>,
    resolution: Resolution,
): Recap? {
    val periodEnd = when (resolution.arcStatus) {
        ArcStatus.COMPLETED -> arc.endDate
        ArcStatus.FAILED -> requireNotNull(resolution.failedOnDate) {
            "a failed arc must carry failedOnDate (R9)"
        }
        else -> return null
    }

    val dayStates = resolution.dayStates
    val periodDates = elapsedDates(arc, periodEnd)

    // Headline (R19) and completion percentage (R8) are two views of one ratio:
    // both read the same countedDates, so they cannot disagree.
    val counted = countedDates(arc, commitments, dayStates, periodEnd)
    val completeDays = counted.count { dayStates.getValue(it) == DayState.COMPLETE }
    val completionPct = completionPct(arc, commitments, dayStates, periodEnd)

    // daysReached: totalDays on a completed arc (dayNumber at endDate), or the
    // day the arc reached before failing (dayNumber at failedOnDate).
    val daysReached = dayNumber(arc, periodEnd)

    // R11's walk, keeping the run's dates as well as its length (R19).
    val run = bestStreakDates(arc, dayStates, periodEnd)

    return Recap(
        status = resolution.arcStatus,
        completeDays = completeDays,
        countedDays = counted.size,
        completionPct = completionPct,
        daysReached = daysReached,
        bestStreak = run.size,
        hardestWeek = hardestWeek(counted, dayStates, arc.startDate, periodEnd),
        commitmentTotals = commitments.map { commitmentTotal(it, periodDates, days) },
        // Only the recap period: a failed arc's later days are left out, even
        // though the resolution has states for them.
        dayStates = periodDates.associateWith { dayStates.getValue(it) },
        bestStreakRun = if (run.isEmpty()) {
            null
        } else {
            StreakRun(
                firstDate = run.first(),
                lastDate = run.last(),
                restDates = run.filter { dayStates.getValue(it) == DayState.REST },
            )
        },
        // Over R8's counted set, so the three add up to countedDays; rest days
        // are never in the counted set, so they're counted over the whole period.
        season = SeasonBreakdown(
            complete = completeDays,
            partial = counted.count { dayStates.getValue(it) == DayState.PARTIAL },
            missed = counted.count { dayStates.getValue(it) == DayState.MISSED },
            rest = periodDates.count { dayStates.getValue(it) == DayState.REST },
        ),
        // For a failed arc the period ends on the failure date, so its state is right there.
        failure = if (resolution.arcStatus == ArcStatus.FAILED) {
            Failure(date = periodEnd, state = dayStates.getValue(periodEnd))
        } else {
            null
        },
    )
}

/**
 * R19 — the ISO week (same keys as R6) with the lowest ratio of complete days
 * to counted days, among weeks with at least 3 counted days. Ties go to the
 * earliest week; null if no week qualifies.
 *
 * [countedDates] is already R8's counted set for the recap period, so bucketing
 * it by ISO week keeps the headline, the completion percentage and the hardest
 * week all citing the same definition of a counted day.
 */
private fun hardestWeek(
    countedDates: List<LocalDate>,
    dayStates: Map<LocalDate, DayState>,
    periodStart: LocalDate,
    periodEnd: LocalDate,
): HardestWeek? {
    val byWeek = countedDates.groupBy { isoWeekKey(it) }

    var hardest: HardestWeek? = null
    // Earliest week first (isoWeekKey's "YYYY-Www" sorts chronologically), and
    // only replace on a strictly lower ratio, so a tie keeps the earliest week.
    for (weekKey in byWeek.keys.sorted()) {
        val datesThisWeek = byWeek.getValue(weekKey)
        if (datesThisWeek.size < 3) continue

        val weekCounted = datesThisWeek.size
        val weekComplete = datesThisWeek.count { dayStates.getValue(it) == DayState.COMPLETE }

        val current = hardest
        // weekComplete/weekCounted < current.completeDays/current.countedDays,
        // cross-multiplied to avoid floating-point comparison (Swift parity).
        val isLower = current == null ||
            weekComplete.toLong() * current.countedDays < current.completeDays.toLong() * weekCounted
        if (isLower) {
            // Monday..Sunday of this ISO week, from any date in it (all share
            // the week). DAY_OF_WEEK is ISO (Mon=1..Sun=7), matching isoWeekKey.
            val anyDate = datesThisWeek.first()
            val weekStart = anyDate.with(ChronoField.DAY_OF_WEEK, 1)
            val weekEnd = anyDate.with(ChronoField.DAY_OF_WEEK, 7)
            hardest = HardestWeek(
                weekKey = weekKey,
                weekStart = weekStart,
                weekEnd = weekEnd,
                completeDays = weekComplete,
                countedDays = weekCounted,
                // Clamp the ISO week to the recap period: an arc starting on a
                // Wednesday shows "7–11 Jan", not Monday the 5th.
                firstDateInPeriod = if (weekStart.isBefore(periodStart)) periodStart else weekStart,
                lastDateInPeriod = if (weekEnd.isAfter(periodEnd)) periodEnd else weekEnd,
            )
        }
    }
    return hardest
}

/**
 * R19 — one commitment's totals over the recap period, across the days it was
 * scheduled and active. [isScheduled] already encodes activeFrom/activeUntil,
 * so a commitment removed mid-arc is counted only over its active days, and a
 * value logged on a day the commitment was not scheduled is never counted.
 * Soft-deleted entries never reach the engine, so there is nothing to exclude
 * here.
 */
private fun commitmentTotal(
    commitment: Commitment,
    periodDates: List<LocalDate>,
    days: List<Day>,
): CommitmentTotal {
    val daysByDate = days.associateBy { it.date }
    // periodDates is ascending, and filter preserves order, so scheduledDates —
    // and therefore the log's first/last below — are in date order.
    val scheduledDates = periodDates.filter { isScheduled(commitment, it) }
    fun entryOn(date: LocalDate): Entry? =
        daysByDate[date]?.entries?.firstOrNull { it.commitmentId == commitment.id }

    return when (commitment.type) {
        CommitmentType.BINARY -> CommitmentTotal.Binary(
            commitmentId = commitment.id,
            daysDone = scheduledDates.count { isSatisfied(commitment, entryOn(it)) },
        )
        CommitmentType.COUNTER, CommitmentType.DURATION -> CommitmentTotal.Measured(
            commitmentId = commitment.id,
            total = scheduledDates.sumOf { entryOn(it)?.value ?: 0.0 },
            daysTargetMet = scheduledDates.count { isSatisfied(commitment, entryOn(it)) },
        )
        CommitmentType.LOG -> {
            val recorded = scheduledDates.mapNotNull { entryOn(it)?.value }
            CommitmentTotal.Log(
                commitmentId = commitment.id,
                first = recorded.firstOrNull(),
                last = recorded.lastOrNull(),
                daysRecorded = recorded.size,
            )
        }
    }
}
