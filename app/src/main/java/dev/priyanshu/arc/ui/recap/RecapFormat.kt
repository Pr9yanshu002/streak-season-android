package dev.priyanshu.arc.ui.recap

import dev.priyanshu.arc.domain.model.DayState
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

// Text for the recap cards. Presentation only: every number passed in already
// came from the engine (R19) or the repository.
//
// Formatters are made inside each function, not stored in top-level vals, so
// they read the device locale when called rather than once when the file
// loads (the same fix as B12 in the create flow).

/** "1 day", "46 days". */
internal fun plural(count: Int, noun: String): String =
    if (count == 1) "1 $noun" else "$count ${noun}s"

/** "22–28 Dec" in one month, "1 Dec – 28 Feb" across months, "22 Dec" for one day. No year: a recap is one arc. */
internal fun dateRange(start: LocalDate, end: LocalDate): String {
    val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    return when {
        start == end -> start.format(dayMonth)
        start.month == end.month && start.year == end.year -> "${start.dayOfMonth}–${end.format(dayMonth)}"
        else -> "${start.format(dayMonth)} – ${end.format(dayMonth)}"
    }
}

/** "14 January". */
internal fun longDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))

/** "Thursday". */
internal fun dayName(day: DayOfWeek): String =
    day.getDisplayName(TextStyle.FULL, Locale.getDefault())

/** Minutes as "41 h 20 min", "2 h", "45 min". */
internal fun durationText(minutes: Double): String {
    val total = minutes.roundToLong()
    val hours = total / 60
    val mins = total % 60
    return when {
        hours == 0L -> "$mins min"
        mins == 0L -> "$hours h"
        else -> "$hours h $mins min"
    }
}

/** "Every day", "Weekdays", "Weekends", or "Mondays, Wednesdays and Fridays". */
internal fun longSchedule(days: Set<DayOfWeek>): String {
    val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    return when (days) {
        DayOfWeek.entries.toSet() -> "Every day"
        weekdays -> "Weekdays"
        weekend -> "Weekends"
        else -> joinWithAnd(days.sorted().map { dayName(it) + "s" })
    }
}

/** "A", "A and B", "A, B and C". */
internal fun joinWithAnd(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items.single()
    else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
}

/** "Days 1 to 18 complete, day 19 missed, days 20 to 30 never reached." Runs of the same state, read in order. */
internal fun daysDescription(days: List<DayState?>): String {
    val parts = mutableListOf<String>()
    var start = 0
    while (start < days.size) {
        var end = start
        while (end + 1 < days.size && days[end + 1] == days[start]) end++
        val range = if (start == end) "day ${start + 1}" else "days ${start + 1} to ${end + 1}"
        parts += "$range ${stateWords(days[start])}"
        start = end + 1
    }
    return parts.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
}

internal fun stateWords(state: DayState?): String = when (state) {
    null -> "never reached"
    DayState.COMPLETE -> "complete"
    DayState.PARTIAL -> "partly done"
    DayState.MISSED -> "missed"
    DayState.REST -> "rest"
    DayState.PENDING, DayState.FUTURE, DayState.OUT_OF_RANGE -> "not counted"
}

internal fun longDateRange(start: LocalDate, end: LocalDate): String =
    if (start==end) longDate(start) else "${longDate(start)} – ${longDate(end)}"