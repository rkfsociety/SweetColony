package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-юнит-тесты детерминизма генерации картин (Pictures.generate).
 * Картина выводится из seed'а, привязанного к номеру уровня: перезапуск
 * уровня не должен менять картину (см. AGENTS.md → Соглашения кода).
 */
class PicturesTest {

    @Test
    fun `generate is deterministic for the same level`() {
        for (level in listOf(1, 5, 42)) {
            val a = Pictures.generate(level)
            val b = Pictures.generate(level)
            assertTrue(
                "Картина уровня $level должна быть стабильной между запусками",
                a.contentDeepEquals(b)
            )
        }
    }

    @Test
    fun `different levels produce different pictures`() {
        assertNotEquals(
            "Разные уровни должны давать разные картины",
            Pictures.generate(1).contentDeepToString(),
            Pictures.generate(2).contentDeepToString()
        )
    }

    @Test
    fun `grid structure matches W and H, values are valid`() {
        val grid = Pictures.generate(1)
        assertEquals("Число строк должно равняться Pictures.H", Pictures.H, grid.size)
        for ((rowIndex, row) in grid.withIndex()) {
            assertEquals("Длина строки $rowIndex должна равняться Pictures.W", Pictures.W, row.size)
            for ((colIndex, value) in row.withIndex()) {
                assert(value == -1 || value >= 0) {
                    "Недопустимое значение в ($rowIndex, $colIndex): $value"
                }
            }
        }
    }
}