package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Регрессия итогов уровня: карточки победы и поражения должны показывать
 * фактический собранный сахар при любом состоянии симуляции.
 */
class SugarResultTest {

    @Test
    fun winShowsAllSugarCollected() {
        val r = SugarResult.of(totalSugar = 120, sugarLeft = 0)
        assertEquals(120, r.total)
        assertEquals(120, r.collected)
        assertEquals(1f, r.fraction, 0f)
    }

    @Test
    fun loseShowsRealPartialResult() {
        val r = SugarResult.of(totalSugar = 100, sugarLeft = 37)
        assertEquals(100, r.total)
        assertEquals(63, r.collected)
        assertTrue(r.fraction in 0.62f..0.64f)
    }

    @Test
    fun outOfRangeValuesAreClamped() {
        val over = SugarResult.of(totalSugar = 50, sugarLeft = -5)
        assertEquals(50, over.collected)
        assertTrue(over.fraction <= 1f)
        val under = SugarResult.of(totalSugar = 50, sugarLeft = 999)
        assertEquals(0, under.collected)
        assertTrue(under.fraction >= 0f)
    }

    @Test
    fun zeroTotalIsProtected() {
        val r = SugarResult.of(totalSugar = 0, sugarLeft = 0)
        assertEquals(1, r.total)
        assertEquals(1f, r.fraction, 0f)
    }

    @Test
    fun moreSugarLeftMeansLessCollected() {
        var previous = -1
        for (left in listOf(80, 60, 40, 20, 10, 0)) {
            val r = SugarResult.of(totalSugar = 80, sugarLeft = left)
            assertEquals(80 - left, r.collected)
            assertTrue("собранное должно расти по мере разбора поля", r.collected > previous)
            previous = r.collected
        }
    }
}
