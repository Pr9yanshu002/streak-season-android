package dev.priyanshu.arc.ui.recap

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// Task 21, recap piece 4a — the text helpers the recap cards use.
class RecapFormatTest {
    private lateinit var previousLocale: Locale

    // Month and day names follow the phone's language; pin it so "22–28 Dec"
    // and "Thursday" are what the tests expect.
    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.UK)
    }

    @After
    fun tearDown() = Locale.setDefault(previousLocale)

    // --- plural ---

    @Test
    fun `plural uses the bare noun only for exactly one`() {
        assertEquals("1 day", plural(1, "day"))
        assertEquals("46 days", plural(46, "day"))
        assertEquals("0 days", plural(0, "day"))
    }

    // --- dateRange ---

    @Test
    fun `date range for a single day shows the day once`() {
        assertEquals("22 Dec", dateRange(LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 22)))
    }

    @Test
    fun `date range within one month names the month once`() {
        assertEquals("22–28 Dec", dateRange(LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun `date range across months names both months with a spaced dash`() {
        assertEquals("1 Dec – 28 Feb", dateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 2, 28)))
    }

    @Test
    fun `date range in the same month of different years names both months`() {
        // Same month, a year apart: not the one-month form, since it isn't one month.
        assertEquals("1 Dec – 28 Dec", dateRange(LocalDate.of(2025, 12, 1), LocalDate.of(2026, 12, 28)))
    }

    // --- longDate / dayName ---

    @Test
    fun `long date is day and full month with no padding and no year`() {
        assertEquals("14 January", longDate(LocalDate.of(2027, 1, 14)))
        assertEquals("5 March", longDate(LocalDate.of(2027, 3, 5)))
    }

    @Test
    fun `day name is the full weekday name`() {
        assertEquals("Thursday", dayName(THURSDAY))
    }

    // --- durationText ---

    @Test
    fun `duration under an hour is minutes only`() {
        assertEquals("45 min", durationText(45.0))
        assertEquals("0 min", durationText(0.0))
    }

    @Test
    fun `duration of whole hours drops the minutes`() {
        assertEquals("1 h", durationText(60.0))
        assertEquals("2 h", durationText(120.0))
    }

    @Test
    fun `duration with hours and minutes shows both`() {
        // 2480 = 41 × 60 + 20
        assertEquals("41 h 20 min", durationText(2480.0))
    }

    @Test
    fun `duration stays in hours past a day`() {
        // 1500 = 25 × 60
        assertEquals("25 h", durationText(1500.0))
    }

    @Test
    fun `duration rounds fractional minutes to the nearest minute`() {
        assertEquals("59 min", durationText(59.4))
        assertEquals("1 h", durationText(59.6))
        assertEquals("1 h 31 min", durationText(90.5)) // half rounds up
    }

    // --- longSchedule ---

    @Test
    fun `schedule of all seven days is every day`() {
        assertEquals("Every day", longSchedule(DayOfWeek.entries.toSet()))
    }

    @Test
    fun `schedule of monday to friday is weekdays`() {
        assertEquals("Weekdays", longSchedule(setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)))
    }

    @Test
    fun `schedule of saturday and sunday is weekends`() {
        assertEquals("Weekends", longSchedule(setOf(SATURDAY, SUNDAY)))
    }

    @Test
    fun `other schedules name the days in week order whatever order they were given`() {
        assertEquals("Mondays, Wednesdays and Fridays", longSchedule(setOf(FRIDAY, MONDAY, WEDNESDAY)))
    }

    @Test
    fun `schedule of one or two days`() {
        assertEquals("Sundays", longSchedule(setOf(SUNDAY)))
        assertEquals("Tuesdays and Thursdays", longSchedule(setOf(THURSDAY, TUESDAY)))
    }

    @Test
    fun `weekdays plus saturday is not called weekdays`() {
        assertEquals(
            "Mondays, Tuesdays, Wednesdays, Thursdays, Fridays and Saturdays",
            longSchedule(setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY)),
        )
    }

    // --- joinWithAnd ---

    @Test
    fun `join with and for none, one, two and three items`() {
        assertEquals("", joinWithAnd(emptyList()))
        assertEquals("A", joinWithAnd(listOf("A")))
        assertEquals("A and B", joinWithAnd(listOf("A", "B")))
        assertEquals("A, B and C", joinWithAnd(listOf("A", "B", "C")))
    }
}
