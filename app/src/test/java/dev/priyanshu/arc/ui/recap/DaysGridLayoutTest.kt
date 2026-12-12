package dev.priyanshu.arc.ui.recap

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Task 21, recap piece 6a: how card 09's grid shrinks so a long arc still fits.
// 310 dp is the grid's width on the design's 390 dp phone: 390 - 2×24 - 2×16.
class DaysGridLayoutTest {
    private val width = 310.dp

    @Test
    fun `a short arc keeps the design's ten columns of 22 dp discs`() {
        // 30 days = 3 rows: 3×22 + 2×10 = 86.
        assertEquals(DaysGridLayout(10, 22.dp, 10.dp), daysGridLayout(30, width, height = 250.dp))
    }

    @Test
    fun `a grid that fits exactly keeps ten columns, one dp less does not`() {
        assertEquals(10, daysGridLayout(30, width, height = 86.dp)?.columns)
        assertEquals(15, daysGridLayout(30, width, height = 85.dp)?.columns)
    }

    @Test
    fun `a part row counts as a whole row`() {
        // 31 days = 4 rows: 4×22 + 3×10 = 118.
        assertEquals(10, daysGridLayout(31, width, height = 118.dp)?.columns)
        assertEquals(15, daysGridLayout(31, width, height = 117.dp)?.columns)
    }

    @Test
    fun `long arcs use more columns and fit the height`() {
        for (days in listOf(90, 120, 200, 365)) {
            val layout = daysGridLayout(days, width, height = 220.dp)!!
            assertTrue("$days days should need more than ten columns", layout.columns > 10)
            assertTrue("$days days should fit 220 dp", heightOf(layout, days) <= 220.dp)
        }
    }

    @Test
    fun `discs never fill their column`() {
        for (days in listOf(30, 90, 120, 365)) {
            val layout = daysGridLayout(days, width, height = 220.dp)!!
            assertTrue(layout.discSize * layout.columns < width)
        }
    }

    @Test
    fun `with too little room for any layout there is no grid`() {
        assertNull(daysGridLayout(365, width, height = 20.dp))
        assertNull(daysGridLayout(30, width, height = (-5).dp)) // the card's padding alone is too tall
    }

    private fun heightOf(layout: DaysGridLayout, days: Int): Dp {
        val rows = (1..days).chunked(layout.columns).size
        return layout.discSize * rows + layout.rowGap * (rows - 1)
    }
}
