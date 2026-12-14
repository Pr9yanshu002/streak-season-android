package dev.priyanshu.arc.ui.recap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Task 21, recap piece 5: which card a tap on the story frame goes to.
// The left third goes back, anywhere else goes forward, nothing past either end.
// A 300-wide card puts the boundary at exactly 100 (300 / 3).
class TapTargetTest {
    private val width = 300f

    @Test
    fun `a tap in the left third goes to the previous card`() {
        assertEquals(2, tapTarget(page = 3, pageCount = 6, tapX = 0f, width = width))
        assertEquals(2, tapTarget(page = 3, pageCount = 6, tapX = 99.9f, width = width))
    }

    @Test
    fun `a tap exactly on the one third line goes forward`() {
        assertEquals(4, tapTarget(page = 3, pageCount = 6, tapX = 100f, width = width))
    }

    @Test
    fun `a tap on the right side goes to the next card`() {
        assertEquals(4, tapTarget(page = 3, pageCount = 6, tapX = 150f, width = width))
        assertEquals(4, tapTarget(page = 3, pageCount = 6, tapX = 300f, width = width))
    }

    @Test
    fun `going back from the first card goes nowhere`() {
        assertNull(tapTarget(page = 0, pageCount = 6, tapX = 10f, width = width))
    }

    @Test
    fun `going forward from the last card goes nowhere`() {
        // Six cards: the last is page 5.
        assertNull(tapTarget(page = 5, pageCount = 6, tapX = 200f, width = width))
    }

    @Test
    fun `the first card can still go forward and the last can still go back`() {
        assertEquals(1, tapTarget(page = 0, pageCount = 6, tapX = 200f, width = width))
        assertEquals(4, tapTarget(page = 5, pageCount = 6, tapX = 10f, width = width))
    }

    @Test
    fun `a single card recap goes nowhere on either side`() {
        assertNull(tapTarget(page = 0, pageCount = 1, tapX = 10f, width = width))
        assertNull(tapTarget(page = 0, pageCount = 1, tapX = 200f, width = width))
    }
}
