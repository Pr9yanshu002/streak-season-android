package dev.priyanshu.arc.ui.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.priyanshu.arc.data.ArcRepository
import dev.priyanshu.arc.data.RecapMilestone
import dev.priyanshu.arc.data.RecapScreenData
import dev.priyanshu.arc.domain.model.ArcStatus
import dev.priyanshu.arc.domain.model.Commitment
import dev.priyanshu.arc.domain.model.CommitmentType
import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.domain.model.MilestoneKind
import dev.priyanshu.arc.domain.model.ScheduleType
import dev.priyanshu.arc.domain.model.Strictness
import dev.priyanshu.arc.domain.rules.recap.CommitmentTotal
import dev.priyanshu.arc.ui.components.formatAmount
import dev.priyanshu.arc.ui.today.spellOut
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import kotlin.math.roundToInt

// Maps RecapScreenData (which already carries the engine's R19 numbers) into
// the ordered list of cards to show. Formatting and the skip rules live here;
// no recap statistic is computed or re-derived (docs/tasks/15). Follows
// TodayViewModel: a real ViewModel driven by RecapRoute's load(arcId), since
// there's no nav library to scope one per visit.
class RecapViewModel(
    private val repository: ArcRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<RecapUiState>(RecapUiState.Loading)
    val state: StateFlow<RecapUiState> = _state.asStateFlow()

    fun load(arcId: String) {
        _state.value = RecapUiState.Loading
        viewModelScope.launch {
            val data = repository.getRecapScreenData(arcId)
            _state.value = data?.toUiState() ?: RecapUiState.Unavailable
        }
    }
}

// internal, not private, so the skip rules can be unit-tested directly on a
// hand-built RecapScreenData without standing up Room (docs/tasks/15).
internal fun RecapScreenData.toUiState(): RecapUiState.Loaded {
    val commitmentsById = commitments.associateBy { it.id }
    val failed = recap.status == ArcStatus.FAILED
    val cards = buildList {
        add(if (failed) madeItTo() else showedUp())
        intentionCard()?.let { add(it) }
        longestStreak()?.let { add(it) }
        toughestWeek()?.let { add(it) }
        add(RecapCard.WhatYouDid(daysReached = recap.daysReached, rows = recap.commitmentTotals.mapNotNull { totalRow(it) }))
        alongTheWay(failed)?.let { add(it) }
        add(wholeSeason())
        add(RecapCard.WhatNext(arcName = arcName, failed = failed, daysReached = recap.daysReached))
    }
    return RecapUiState.Loaded(cards)
}

private fun RecapScreenData.showedUp() = RecapCard.ShowedUp(
    arcName = arcName,
    dateRange = dateRange(startDate, endDate),
    plannedDays = plannedDays,
    completeDays = recap.completeDays,
    countedDays = recap.countedDays,
    hadRestDays = recap.season.rest > 0,
)

private fun RecapScreenData.madeItTo(): RecapCard.MadeItTo {
    val failure = requireNotNull(recap.failure) { "a failed recap always carries its failure (R19)" }
    // The recap period is day 1 to the failure, in order (piece 2); every
    // planned day after that was never reached.
    val reached = recap.dayStates.values.toList()
    val days = reached + List((plannedDays - reached.size).coerceAtLeast(0)) { null }
    return RecapCard.MadeItTo(
        arcName = arcName,
        strictness = when (strictness) {
            Strictness.STRICT -> "Strict"
            Strictness.STANDARD -> "Standard"
            Strictness.CHILL -> "Chill"
        },
        dateRange = dateRange(startDate, endDate),
        plannedDays = plannedDays,
        dayReached = recap.daysReached,
        completeDays = recap.completeDays,
        countedDays = recap.countedDays,
        failureDate = longDate(failure.date),
        failureWasMissed = failure.state == DayState.MISSED,
        days = days,
        daysDescription = daysDescription(days)
    )
}

private fun RecapScreenData.intentionCard(): RecapCard.Intention? {
    val text = intention?.trim()
    if (text.isNullOrEmpty()) return null
    return RecapCard.Intention(
        writtenOn = longDate(startDate),
        text = text,
        daysLater = spelled(recap.daysReached, "day") + " later",
    )
}

private fun RecapScreenData.longestStreak(): RecapCard.LongestStreak? {
    val run = recap.bestStreakRun ?: return null
    val before = run.firstDate.minusDays(1)
    val after = run.lastDate.plusDays(1)
    // The run plus one day either side, when those days are in the recap period.
    val stripStates = recap.dayStates.filterKeys {!it.isBefore(before) and !it.isAfter(after)}
    val restCount = run.restDates.size
    val restNote = when {
        restCount == 0 -> null
        restCount == 1 -> "A rest day on ${longDate(run.restDates.single())} kept it going."
        restCount <= 3 -> "Rest days on ${joinWithAnd(run.restDates.map(::longDate))} kept it going."
        else -> "${spellOut(restCount)} rest days kept it going."
    }
    // "From 13 January to 6 February: a missed day, then 23 days in a row,
    // 1 rest day among them, then a partly done day."
    val inARow = plural(recap.bestStreak, "day") + " in a row" +
            if (restCount > 0) ", ${plural(restCount, "rest day")} among them" else ""
    val parts = listOfNotNull(
        recap.dayStates[before]?.let { "a ${stateWords(it)} day" },
        inARow,
        recap.dayStates[after]?.let { "a ${stateWords(it)} day" },
    )

    return RecapCard.LongestStreak(
        days = recap.bestStreak,
        dateRange = longDateRange(run.firstDate, run.lastDate),
        restNote = restNote,
        strip = stripStates.map {(date,state) -> StripDay(state, date!=before && date!=after)},
        stripDescription = "From ${longDate(stripStates.keys.first())} to ${longDate(stripStates.keys.last())}: " +
                parts.joinToString(", then ") + ".",
    )
}

private fun RecapScreenData.toughestWeek(): RecapCard.ToughestWeek? {
    val hardest = recap.hardestWeek ?: return null
    val dates = (0L..6L).map { hardest.weekStart.plusDays(it) }
    val week = dates.map { recap.dayStates[it] }           // null outside the recap period
    val daysInArc = week.count { it != null }
    val restDays = dates.filter { recap.dayStates[it] == DayState.REST }
    // Explain the gap only when rest days are the whole reason for it. A day
    // with nothing required also drops out (R8), and the note would be wrong then.
    val restNote = if (restDays.isNotEmpty() && hardest.countedDays == daysInArc - restDays.size) {
        val names = joinWithAnd(restDays.map { dayName(it.dayOfWeek) })
        val verb = if (restDays.size == 1) "was a rest day" else "were rest days"
        "$names $verb, so the week counts ${spelled(hardest.countedDays, "day").lowercase()}, " +
                "not ${spellOut(daysInArc).lowercase()}."
    } else {
        null
    }
    val weekDescription = dates.zip(week).joinToString(", ") { (date, state) ->
        "${dayName(date.dayOfWeek)} ${if (state == null) "not part of the arc" else stateWords(state)}"
    } + "."
    return RecapCard.ToughestWeek(
        dateRange = dateRange(hardest.firstDateInPeriod, hardest.lastDateInPeriod),
        completeDays = hardest.completeDays,
        countedDays = hardest.countedDays,
        week = week,
        restNote = restNote,
        weekDescription = weekDescription
    )
}

private fun RecapScreenData.totalRow(total: CommitmentTotal): TotalRow? {
    val commitment = commitments.firstOrNull { it.id == total.commitmentId } ?: return null
    val unit = commitment.unit?.trim().orEmpty()
    val isBonus = !commitment.isRequired
    return when (total) {
        is CommitmentTotal.Binary -> TotalRow(
            name = commitment.name,
            isBonus = isBonus,
            amount = plural(total.daysDone, "day"),
            detail = longSchedule(commitment.scheduleDaySet()),
        )
        is CommitmentTotal.Measured -> {
            // Time is stored in minutes (schema.sql); everything else is shown as typed.
            val isTime = commitment.type == CommitmentType.DURATION
            fun amountOf(value: Double) = if (isTime) durationText(value) else "${formatAmount(value)} $unit".trim()
            val days = plural(total.daysTargetMet, "day")
            val target = commitment.targetValue
            TotalRow(
                name = commitment.name,
                isBonus = isBonus,
                amount = amountOf(total.total),
                detail = when {
                    target == null -> "Target met on $days"
                    isTime -> "${amountOf(target)} or more on $days"
                    else -> "${amountOf(target)} target met on $days"
                },
            )
        }
        is CommitmentTotal.Log -> {
            // first/last are cross-module properties, so bind them before the null check.
            val first = total.first
            val last = total.last
            if (first == null || last == null) {
                TotalRow(commitment.name, isBonus, amount = "No readings", detail = "Never logged")
            } else {
                TotalRow(
                    name = commitment.name,
                    isBonus = isBonus,
                    amount = "${formatAmount(first)} → ${formatAmount(last)} $unit".trim(),
                    detail = "Logged on ${plural(total.daysRecorded, "day")} · first and last reading",
                )
            }
        }
    }
}

private fun RecapScreenData.alongTheWay(failed: Boolean): RecapCard.AlongTheWay? {
    // START anchors the timeline; the card lists the points that were crossed.
    val rows = milestones
        .filter { it.kind != MilestoneKind.START }
        .sortedBy { it.date }
        .map { it.toRow(failed) }
    if (rows.isEmpty()) return null
    return RecapCard.AlongTheWay(checkpoints = spelled(rows.size, "checkpoint"), rows = rows)
}

private fun RecapScreenData.wholeSeason(): RecapCard.WholeSeason {
    // Rows run from the Monday of the first week to the Sunday of the last, so
    // every row lines up M..S; days outside the recap period are null.
    val lastDate = recap.dayStates.keys.lastOrNull() ?: endDate
    val firstMonday = startDate.with(DayOfWeek.MONDAY)
    val lastSunday = lastDate.with(DayOfWeek.SUNDAY)
    val weeks = generateSequence(firstMonday) { it.plusWeeks(1) }
        .takeWhile { !it.isAfter(lastSunday) }
        .map { monday -> (0L..6L).map { recap.dayStates[monday.plusDays(it)] } }
        .toList()
    return RecapCard.WholeSeason(
        percent = (recap.completionPct * 100).roundToInt(),
        completeDays = recap.completeDays,
        countedDays = recap.countedDays,
        weeks = weeks,
        breakdown = recap.season,
    )
}

private fun RecapMilestone.toRow(failed: Boolean) = MilestoneRow(
    title = when (kind) {
        MilestoneKind.START -> "Started"
        MilestoneKind.P25 -> "A quarter of the way there"
        MilestoneKind.P50 -> "Halfway there"
        MilestoneKind.P75 -> "Three quarters there"
        MilestoneKind.FINAL -> if (failed) "Arc ended" else "Finished"
    },
    dayNumber = dayNumber,
    date = longDate(date),
    reflection = reflection?.takeIf { it.isNotBlank() },
)

// "Ninety days", "One checkpoint". spellOut already capitalises the first letter.
private fun spelled(count: Int, noun: String): String =
    "${spellOut(count)} ${if (count == 1) noun else noun + "s"}"

// The stored '1,3,5' as days of the week, only to describe the schedule.
// Whether a commitment counts on a date is still decided by the engine (R3).
private fun Commitment.scheduleDaySet(): Set<DayOfWeek> = when (scheduleType) {
    ScheduleType.DAILY -> DayOfWeek.entries.toSet()
    ScheduleType.WEEKDAYS -> scheduleDays.orEmpty().split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .map { DayOfWeek.of(it) }
        .toSet()
}