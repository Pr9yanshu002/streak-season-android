package dev.priyanshu.arc.ui.recap

import dev.priyanshu.arc.domain.model.DayState
import dev.priyanshu.arc.domain.rules.recap.SeasonBreakdown

sealed interface RecapUiState {
    data object Loading : RecapUiState

    // No recap to show: the arc doesn't exist, or hasn't ended.
    data object Unavailable : RecapUiState

    // The cards in order, skip rules already applied: a skipped card is absent
    // from the list, never a blank page.
    data class Loaded(val cards: List<RecapCard>) : RecapUiState
}

// One card in the pager. Values arrive display-ready (dates, units, plurals)
// but separate, so each card can lay them out the way its design does. Every
// number came from recap() (R19) or the repository; none is worked out here.
sealed interface RecapCard {
    // 01: opens a completed arc's recap.
    data class ShowedUp(
        val arcName: String,
        val dateRange: String,          // "1 Dec – 28 Feb"
        val plannedDays: Int,           // 90
        val completeDays: Int,          // 72
        val countedDays: Int,           // 84
        val hadRestDays: Boolean,       // "Rest days aren't counted…" shows only when true
    ) : RecapCard

    // 09: opens a failed arc's recap, in place of ShowedUp.
    data class MadeItTo(
        val arcName: String,
        val strictness: String,         // "Strict"
        val dateRange: String,
        val plannedDays: Int,           // 30: the plan
        val dayReached: Int,            // 19: how far it got
        val completeDays: Int,
        val countedDays: Int,
        val failureDate: String,        // "24 January"
        val failureWasMissed: Boolean,  // false = a partly done day (R9 fails on both)
        val days: List<DayState?>,      // every planned day in order; null = never reached
        val daysDescription: String,    // the grid read aloud: "Days 1 to 18 complete, day 19 missed, …"
    ) : RecapCard

    // 02
    data class Intention(
        val writtenOn: String,          // "1 December"
        val text: String,
        val daysLater: String,          // "Ninety days later"
    ) : RecapCard

    // 03
    data class LongestStreak(
        val days: Int,
        val dateRange: String,          // "14 Jan – 5 Feb"
        val restNote: String?,    // ["22 January"]
        val strip: List<StripDay>,      // the run plus the day either side, in date order
        val stripDescription: String,
    ) : RecapCard

    // 04
    data class ToughestWeek(
        val dateRange: String,          // "22–28 Dec": only the week's days inside the arc
        val completeDays: Int,
        val countedDays: Int,
        val week: List<DayState?>,      // Monday..Sunday; null = not part of the arc
        val restNote: String?,          // only when rest days explain the whole gap
        val weekDescription: String,
    ) : RecapCard

    // 05
    data class WhatYouDid(
        val daysReached: Int,           // "Across 90 days"
        val rows: List<TotalRow>,
    ) : RecapCard

    // 06
    data class AlongTheWay(
        val checkpoints: String,        // "Four checkpoints"
        val rows: List<MilestoneRow>,
    ) : RecapCard

    // 07
    data class WholeSeason(
        val percent: Int,
        val completeDays: Int,
        val countedDays: Int,
        val weeks: List<List<DayState?>>, // one row per week, Monday first; null outside the period
        val breakdown: SeasonBreakdown,
    ) : RecapCard

    // 08 and 10
    data class WhatNext(val arcName: String, val failed: Boolean, val daysReached: Int) : RecapCard
}

// Parts of a card, not cards themselves, so they sit outside RecapCard.
data class StripDay(val state: DayState, val inRun: Boolean)
data class TotalRow(val name: String, val isBonus: Boolean, val amount: String, val detail: String)
data class MilestoneRow(val title: String, val dayNumber: Int, val date: String, val reflection: String?)
