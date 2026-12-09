package dev.priyanshu.arc.domain.rules

import dev.priyanshu.arc.domain.fixtures.CommitmentTotalExpectDto
import dev.priyanshu.arc.domain.fixtures.FixtureDto
import dev.priyanshu.arc.domain.fixtures.FixtureLoader
import dev.priyanshu.arc.domain.fixtures.parseArcStatus
import dev.priyanshu.arc.domain.fixtures.parseCommitmentStatus
import dev.priyanshu.arc.domain.fixtures.parseDayState
import dev.priyanshu.arc.domain.fixtures.parseMilestoneKind
import dev.priyanshu.arc.domain.fixtures.toDomain
import dev.priyanshu.arc.domain.rules.recap.CommitmentTotal
import dev.priyanshu.arc.domain.rules.recap.Failure
import dev.priyanshu.arc.domain.rules.recap.HardestWeek
import dev.priyanshu.arc.domain.rules.recap.SeasonBreakdown
import dev.priyanshu.arc.domain.rules.recap.StreakRun
import dev.priyanshu.arc.domain.rules.recap.recap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime

// One dynamic test per fixture in contract/fixtures, named after the
// fixture's id. Right now RulesEngine.resolve() is a TODO(), so every one of
// these is expected to fail with NotImplementedError — that's the harness
// being verified, not engine coverage.
class RulesEngineFixtureTest {

    @TestFactory
    fun fixtures(): List<DynamicTest> =
        FixtureLoader.loadAll().map { fixture ->
            DynamicTest.dynamicTest(fixture.id) { runFixture(fixture) }
        }

    private fun runFixture(fixture: FixtureDto) {
        val resolution = RulesEngine.resolve(
            arc = fixture.arc.toDomain(),
            commitments = fixture.commitments.map { it.toDomain() },
            days = fixture.days.map { it.toDomain() },
            now = LocalDateTime.parse(fixture.now),
        )
        val expect = fixture.expect

        expect.effectiveToday?.let {
            assertEquals(LocalDate.parse(it), resolution.effectiveToday, "[${fixture.id}] effective_today")
        }

        expect.dayStates?.forEach { (dateStr, stateStr) ->
            assertEquals(
                parseDayState(stateStr),
                resolution.dayStates[LocalDate.parse(dateStr)],
                "[${fixture.id}] day_states[$dateStr]",
            )
        }

        expect.currentStreak?.let {
            assertEquals(it, resolution.currentStreak, "[${fixture.id}] current_streak")
        }

        expect.bestStreak?.let {
            assertEquals(it, resolution.bestStreak, "[${fixture.id}] best_streak")
        }

        expect.restTokensRemaining?.forEach { (week, remaining) ->
            assertEquals(
                remaining,
                resolution.restTokensRemaining[week],
                "[${fixture.id}] rest_tokens_remaining[$week]",
            )
        }

        expect.completionPct?.let {
            assertEquals(round4(it), round4(resolution.completionPct), "[${fixture.id}] completion_pct")
        }

        // failed_on_date is only meaningful alongside arc_status
        // (fixtures/README.md) — asserted together so there's never a need to
        // tell "key omitted" apart from "key present but null".
        expect.arcStatus?.let { rawStatus ->
            assertEquals(parseArcStatus(rawStatus), resolution.arcStatus, "[${fixture.id}] arc_status")
            assertEquals(
                expect.failedOnDate?.let(LocalDate::parse),
                resolution.failedOnDate,
                "[${fixture.id}] failed_on_date",
            )
        }

        expect.sealedDates?.let {
            assertEquals(it.map(LocalDate::parse).toSet(), resolution.sealedDates, "[${fixture.id}] sealed_dates")
        }

        expect.dayNumber?.let {
            assertEquals(it, resolution.dayNumber, "[${fixture.id}] day_number")
        }

        expect.totalDays?.let {
            assertEquals(it, resolution.totalDays, "[${fixture.id}] total_days")
        }

        expect.commitmentStatuses?.forEach { (dateStr, statusesByCommitmentId) ->
            val date = LocalDate.parse(dateStr)
            statusesByCommitmentId.forEach { (commitmentId, statusStr) ->
                assertEquals(
                    parseCommitmentStatus(statusStr),
                    resolution.commitmentStatuses[date]?.get(commitmentId),
                    "[${fixture.id}] commitment_statuses[$dateStr][$commitmentId]",
                )
            }
        }

        // Whole-map comparison, not key-by-key (fixtures/README.md) — a kind
        // the engine returns that the fixture doesn't list must fail, the
        // same reasoning as commit_status_no_missing_keys. A partial
        // assertion would let a threshold firing too early pass silently.
        expect.requiredMilestones?.let { expectedRaw ->
            val expected = expectedRaw.entries.associate { (kind, date) ->
                parseMilestoneKind(kind) to LocalDate.parse(date)
            }
            assertEquals(expected, resolution.requiredMilestones, "[${fixture.id}] required_milestones")
        }

        // R19 — the recap is a separate pure function over the same inputs plus
        // the resolution. Asserted whole (README.md): when present and not
        // is_null, every field including hardest_week and the full
        // commitment_totals set must match.
        expect.recap?.let { recapExpect ->
            val recap = recap(
                arc = fixture.arc.toDomain(),
                commitments = fixture.commitments.map { it.toDomain() },
                days = fixture.days.map { it.toDomain() },
                resolution = resolution,
            )
            if (recapExpect.isNull) {
                assertNull(recap, "[${fixture.id}] recap should be null")
                return@let
            }
            requireNotNull(recap) { "[${fixture.id}] recap was null but the fixture expects a value" }

            assertEquals(parseArcStatus(recapExpect.status!!), recap.status, "[${fixture.id}] recap.status")
            assertEquals(recapExpect.completeDays, recap.completeDays, "[${fixture.id}] recap.complete_days")
            assertEquals(recapExpect.countedDays, recap.countedDays, "[${fixture.id}] recap.counted_days")
            assertEquals(round4(recapExpect.completionPct!!), round4(recap.completionPct), "[${fixture.id}] recap.completion_pct")
            assertEquals(recapExpect.daysReached, recap.daysReached, "[${fixture.id}] recap.days_reached")
            assertEquals(recapExpect.bestStreak, recap.bestStreak, "[${fixture.id}] recap.best_streak")

            val expectedHardest = recapExpect.hardestWeek?.let {
                HardestWeek(
                    weekKey = it.weekKey,
                    weekStart = LocalDate.parse(it.weekStart),
                    weekEnd = LocalDate.parse(it.weekEnd),
                    completeDays = it.completeDays,
                    countedDays = it.countedDays,
                    firstDateInPeriod = LocalDate.parse(it.firstDateInPeriod),
                    lastDateInPeriod = LocalDate.parse(it.lastDateInPeriod),
                )
            }
            assertEquals(expectedHardest, recap.hardestWeek, "[${fixture.id}] recap.hardest_week")

            // R19 additions. day_states and season are required on every
            // non-null recap; best_streak_run and failure omitted mean "none".
            val expectedRecapStates = requireNotNull(recapExpect.dayStates) {
                "[${fixture.id}] recap.day_states is required when the recap is not null"
            }.entries.associate { (date, state) -> LocalDate.parse(date) to parseDayState(state) }
            assertEquals(expectedRecapStates, recap.dayStates, "[${fixture.id}] recap.day_states")
            // The map must also be in date order (R19: "in date order").
            assertEquals(recap.dayStates.keys.sorted(), recap.dayStates.keys.toList(), "[${fixture.id}] recap.day_states order")

            val expectedRun = recapExpect.bestStreakRun?.let {
                StreakRun(
                    firstDate = LocalDate.parse(it.firstDate),
                    lastDate = LocalDate.parse(it.lastDate),
                    restDates = it.restDates.map(LocalDate::parse),
                )
            }
            assertEquals(expectedRun, recap.bestStreakRun, "[${fixture.id}] recap.best_streak_run")

            val expectedSeason = requireNotNull(recapExpect.season) {
                "[${fixture.id}] recap.season is required when the recap is not null"
            }.let { SeasonBreakdown(complete = it.complete, partial = it.partial, missed = it.missed, rest = it.rest) }
            assertEquals(expectedSeason, recap.season, "[${fixture.id}] recap.season")

            val expectedFailure = recapExpect.failure?.let {
                Failure(date = LocalDate.parse(it.date), state = parseDayState(it.state))
            }
            assertEquals(expectedFailure, recap.failure, "[${fixture.id}] recap.failure")

            val expectedTotals = recapExpect.commitmentTotals!!.entries.associate { (id, dto) ->
                id to dto.toCommitmentTotal(id)
            }
            val actualTotals = recap.commitmentTotals.associateBy { it.commitmentId }
            assertEquals(expectedTotals, actualTotals, "[${fixture.id}] recap.commitment_totals")
        }
    }

    // completion_pct compares to 4 decimal places, round half up (README.md).
    private fun round4(value: Double): BigDecimal =
        BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP)

    // first/last are legitimately null for a log with nothing recorded, so they
    // are not required; every other field is, for its kind.
    private fun CommitmentTotalExpectDto.toCommitmentTotal(id: String): CommitmentTotal = when (kind) {
        "binary" -> CommitmentTotal.Binary(id, requireNotNull(daysDone) { "binary total needs days_done" })
        "measured" -> CommitmentTotal.Measured(
            id,
            requireNotNull(total) { "measured total needs total" },
            requireNotNull(daysTargetMet) { "measured total needs days_target_met" },
        )
        "log" -> CommitmentTotal.Log(id, first, last, requireNotNull(daysRecorded) { "log total needs days_recorded" })
        else -> error("unknown commitment total kind '$kind'")
    }
}
