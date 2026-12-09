package dev.priyanshu.arc.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.priyanshu.arc.domain.model.ArcStatus
import dev.priyanshu.arc.domain.model.CommitmentType
import dev.priyanshu.arc.domain.model.MilestoneKind
import dev.priyanshu.arc.domain.model.ScheduleType
import dev.priyanshu.arc.domain.model.Strictness
import dev.priyanshu.arc.domain.rules.recap.CommitmentTotal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Guards the repository->recap glue that no other test covers: loading the arc,
// commitments, days and milestones from Room, resolving, calling recap(), and
// pulling intention + milestone reflections. recap() itself is pinned by the
// :domain fixtures; RecapViewModelTest pins the mapping. This is the Room
// round-trip in between (docs/tasks/15).
@RunWith(RobolectricTestRunner::class)
class ArcRepositoryRecapTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: ArcRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // Well past the arc's end date, so the engine resolves it completed.
        val clock = FakeClock(LocalDateTime.of(LocalDate.of(2026, 1, 20), LocalTime.of(10, 0)))
        repository = ArcRepository(
            database.arcDao(),
            database.commitmentDao(),
            database.dayDao(),
            database.entryDao(),
            database.milestoneDao(),
            clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `getRecapScreenData returns the recap, intention, commitments and milestone reflections`() = runTest {
        // 5-day arc, Jan 1-5. Gym (required) done on 1,2,3,5 (missed 4). Weight
        // (bonus log) recorded on 1 and 5. Completed by the time clock says Jan 20.
        val created = repository.createArc(
            name = "January",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 1, 5),
            strictness = Strictness.STANDARD,
            restTokensPerWeek = 0,
            backfillDays = 2,
            dayBoundaryHour = 4,
            commitments = listOf(
                NewCommitment(name = "Gym", type = CommitmentType.BINARY, isRequired = true, scheduleType = ScheduleType.DAILY),
                NewCommitment(name = "Weight", type = CommitmentType.LOG, unit = "kg", isRequired = false, scheduleType = ScheduleType.DAILY),
            ),
            intention = "Prove the recap pipeline works.",
        )
        val arcId = (created as CreateArcResult.Created).arcId
        val commitments = repository.getCommitments(arcId)
        val gymId = commitments.first { it.name == "Gym" }.id
        val weightId = commitments.first { it.name == "Weight" }.id

        for (day in listOf(1, 2, 3, 5)) {
            repository.recordEntry(arcId, LocalDate.of(2026, 1, day), gymId, 1.0)
        }
        repository.recordEntry(arcId, LocalDate.of(2026, 1, 1), weightId, 70.0)
        repository.recordEntry(arcId, LocalDate.of(2026, 1, 5), weightId, 68.0)

        // Materialise milestones and leave a reflection on p50.
        repository.reconcile(arcId)
        val p50Id = database.milestoneDao().observeByArc(arcId).first().first { it.kind == "p50" }.id
        repository.acknowledgeMilestones(listOf(p50Id), reflection = "Halfway felt good.", reflectionMilestoneId = p50Id)

        val data = repository.getRecapScreenData(arcId)
        assertNotNull(data)
        data!!

        // Recap numbers (R19) survived the Room round-trip.
        assertEquals(ArcStatus.COMPLETED, data.recap.status)
        assertEquals(4, data.recap.completeDays)
        assertEquals(5, data.recap.countedDays)
        assertEquals(0.8, data.recap.completionPct, 0.0001)
        assertEquals(5, data.recap.daysReached)
        assertEquals(3, data.recap.bestStreak)

        val hardest = requireNotNull(data.recap.hardestWeek)
        assertEquals("2026-W01", hardest.weekKey)
        assertEquals(LocalDate.of(2025, 12, 29), hardest.weekStart)
        assertEquals(LocalDate.of(2026, 1, 4), hardest.weekEnd)
        assertEquals(3, hardest.completeDays)
        assertEquals(4, hardest.countedDays)

        // The bits recap() does not carry: intention, the commitments, the totals.
        assertEquals("Prove the recap pipeline works.", data.intention)
        assertEquals(setOf("Gym", "Weight"), data.commitments.map { it.name }.toSet())

        val totalsById = data.recap.commitmentTotals.associateBy { it.commitmentId }
        assertEquals(CommitmentTotal.Binary(gymId, daysDone = 4), totalsById[gymId])
        assertEquals(CommitmentTotal.Log(weightId, first = 70.0, last = 68.0, daysRecorded = 2), totalsById[weightId])

        // Milestones come from the table with their reflections.
        val milestones = data.milestones.associateBy { it.kind }
        assertEquals("Halfway felt good.", milestones[MilestoneKind.P50]?.reflection)
        assertNull(milestones[MilestoneKind.P75]?.reflection)
        assertNotNull(milestones[MilestoneKind.START])
    }

    @Test
    fun `getRecapScreenData returns null for an arc that has not ended`() = runTest {
        val created = repository.createArc(
            name = "Active",
            startDate = LocalDate.of(2026, 1, 15),
            endDate = LocalDate.of(2026, 2, 15),
            strictness = Strictness.STANDARD,
            restTokensPerWeek = 0,
            backfillDays = 2,
            dayBoundaryHour = 4,
            commitments = listOf(
                NewCommitment(name = "Gym", type = CommitmentType.BINARY, isRequired = true, scheduleType = ScheduleType.DAILY),
            ),
        )
        val arcId = (created as CreateArcResult.Created).arcId

        // Clock is Jan 20, inside Jan 15 - Feb 15, so the arc is still active.
        assertNull(repository.getRecapScreenData(arcId))
    }

    // --- Recap piece 3: plannedDays, strictness, milestone day numbers, unknown id ---
    //
    // Baseline for these: a 10-day standard arc, Tue Jan 6 - Thu Jan 15, one
    // required daily commitment done every day. The clock (Jan 20) is past the
    // end, so it resolves completed. Starting on the 6th (not the 1st) keeps
    // day numbers different from day-of-month, so they can't pass by accident.

    @Test
    fun `getRecapScreenData returns null for an unknown arc id instead of crashing`() = runTest {
        assertNull(repository.getRecapScreenData("no-such-arc"))
    }

    @Test
    fun `a completed arc's planned days, strictness, name and dates come from the arc`() = runTest {
        val arcId = endedArc()

        val data = requireNotNull(repository.getRecapScreenData(arcId))

        assertEquals("Ten Days", data.arcName)
        assertEquals(LocalDate.of(2026, 1, 6), data.startDate)
        assertEquals(LocalDate.of(2026, 1, 15), data.endDate)
        // Jan 6-15 = 10 days; a completed arc reaches all of them.
        assertEquals(10, data.plannedDays)
        assertEquals(10, data.recap.daysReached)
        assertEquals(Strictness.STANDARD, data.strictness)
    }

    @Test
    fun `a failed arc's planned days are the full length, not the day it reached`() = runTest {
        // Strict, Jan 6-19 (14 days). Done Jan 6, 7, 8; Jan 9 missed and sealed
        // by Jan 20 (backfill 2), so it fails on Jan 9 = day 4.
        val arcId = endedArc(
            strictness = Strictness.STRICT,
            endDate = LocalDate.of(2026, 1, 19),
            doneDays = listOf(6, 7, 8),
        )

        val data = requireNotNull(repository.getRecapScreenData(arcId))

        assertEquals(ArcStatus.FAILED, data.recap.status)
        assertEquals(14, data.plannedDays)
        assertEquals(4, data.recap.daysReached)
        assertEquals(Strictness.STRICT, data.strictness)
    }

    @Test
    fun `each milestone carries its day number counted from the arc's start`() = runTest {
        // R12 on a 10-day arc: start = day 1; p25 = first day >= 2.5 -> 3;
        // p50 = 5; p75 = first day >= 7.5 -> 8; final = day 10.
        val arcId = endedArc()
        repository.reconcile(arcId)

        val data = requireNotNull(repository.getRecapScreenData(arcId))
        val days = data.milestones.associate { it.kind to (it.date to it.dayNumber) }

        assertEquals(LocalDate.of(2026, 1, 6) to 1, days[MilestoneKind.START])
        assertEquals(LocalDate.of(2026, 1, 8) to 3, days[MilestoneKind.P25])
        assertEquals(LocalDate.of(2026, 1, 10) to 5, days[MilestoneKind.P50])
        assertEquals(LocalDate.of(2026, 1, 13) to 8, days[MilestoneKind.P75])
        assertEquals(LocalDate.of(2026, 1, 15) to 10, days[MilestoneKind.FINAL])
    }

    @Test
    fun `a failed arc's final milestone is numbered by the failure day`() = runTest {
        // Same failed arc as above: final is dated failed_on_date (R12), Jan 9 = day 4.
        val arcId = endedArc(
            strictness = Strictness.STRICT,
            endDate = LocalDate.of(2026, 1, 19),
            doneDays = listOf(6, 7, 8),
        )
        repository.reconcile(arcId)

        val data = requireNotNull(repository.getRecapScreenData(arcId))
        val final = requireNotNull(data.milestones.firstOrNull { it.kind == MilestoneKind.FINAL })

        assertEquals(LocalDate.of(2026, 1, 9), final.date)
        assertEquals(4, final.dayNumber)
    }

    /** The baseline arc: starts Jan 6, one required daily commitment, done on [doneDays] (of January). */
    private suspend fun endedArc(
        strictness: Strictness = Strictness.STANDARD,
        endDate: LocalDate = LocalDate.of(2026, 1, 15),
        doneDays: List<Int> = (6..15).toList(),
    ): String {
        val created = repository.createArc(
            name = "Ten Days",
            startDate = LocalDate.of(2026, 1, 6),
            endDate = endDate,
            strictness = strictness,
            restTokensPerWeek = 0,
            backfillDays = 2,
            dayBoundaryHour = 4,
            commitments = listOf(
                NewCommitment(name = "Gym", type = CommitmentType.BINARY, isRequired = true, scheduleType = ScheduleType.DAILY),
            ),
        )
        val arcId = (created as CreateArcResult.Created).arcId
        val gymId = repository.getCommitments(arcId).single().id
        for (day in doneDays) {
            repository.recordEntry(arcId, LocalDate.of(2026, 1, day), gymId, 1.0)
        }
        return arcId
    }
}
