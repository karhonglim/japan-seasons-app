package io.github.karhonglim.japanseasons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SeasonsTest {
    private val fuji = Window.parse("11-15", "02-28")   // runs past New Year
    private val sakura = Window.parse("03-20", "04-15")
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun windowIncludesItsFirstAndLastDay() {
        assertTrue(d("2027-03-20") in sakura); assertTrue(d("2027-04-15") in sakura)
        assertFalse(d("2027-03-19") in sakura); assertFalse(d("2027-04-16") in sakura)
    }

    @Test fun windowPastNewYear() {
        assertTrue(d("2026-12-31") in fuji); assertTrue(d("2027-01-01") in fuji); assertTrue(d("2027-02-28") in fuji)
        assertFalse(d("2027-03-01") in fuji); assertFalse(d("2026-11-14") in fuji)
    }

    @Test fun monthsAWindowTouches() {
        assertEquals(listOf(1, 2, 11, 12), (1..12).filter(fuji::touches))
        assertEquals(listOf(3, 4), (1..12).filter(sakura::touches))
    }

    @Test fun nextStartRollsOverToNextYear() {
        assertEquals(d("2027-03-20"), sakura.nextStart(d("2026-12-27")))
        assertEquals(d("2027-03-20"), sakura.nextStart(d("2027-03-20")))
        assertEquals(d("2028-03-20"), sakura.nextStart(d("2027-03-21")))
        assertEquals(1, Window.parse("01-01", "01-10").daysUntilStart(d("2026-12-31")))
    }

    @Test fun waitingInWords() {
        assertEquals("today", inDays(0)); assertEquals("tomorrow", inDays(1)); assertEquals("in 13 days", inDays(13))
        assertEquals("in about 2 weeks", inDays(14)); assertEquals("in about 3 months", inDays(83))
    }
}
