package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-юнит-тесты детерминизма генерации буфера гнёзд (Game.setupNests +
 * setupLinks, seed Random(levelNumber * 31L + 7) — docs/architecture.md → Детерминизм).
 *
 * isBufferSolvable() — private; его стабильность проверяется косвенно:
 * решение о приёме/откате связок фиксируется в linkId гнёзд буфера, поэтому
 * идентичный расклад linkId у двух экземпляров одного уровня означает
 * идентичную цепочку решений isBufferSolvable().
 */
class NestsTest {

    /** Полное описание раскладки буфера: цвет : запас : linkId по колонкам. */
    private fun layoutDescriptor(game: Game): String =
        game.columns.joinToString(" | ") { col ->
            col.joinToString(", ") { "${it.colorIndex}:${it.antsTotal}:${it.linkId}" }
        }

    /** Матрица причин блокировки постановки — детерминированная функция буфера. */
    private fun reasonMatrix(game: Game): String =
        (0 until Game.COLS).joinToString(";") { c ->
            (0 until Game.VISIBLE + 2).joinToString(",") { r ->
                "${game.blockReason(c, r)}#${game.canPlaceNest(c, r)}"
            }
        }

    @Test
    fun `nest buffer layout is deterministic for the same level`() {
        for (level in listOf(1, 2, 5, 42)) {
            val a = Game(level)
            val b = Game(level)
            assertEquals(
                "Раскладка гнёзд уровня $level должна быть стабильной между запусками",
                layoutDescriptor(a), layoutDescriptor(b)
            )
            assertEquals("sugarLeft должен совпадать", a.sugarLeft, b.sugarLeft)
            assertEquals(
                "Решения canPlaceNest/blockReason (в т.ч. приём связок через isBufferSolvable) " +
                    "должны быть детерминированы",
                reasonMatrix(a), reasonMatrix(b)
            )
        }
    }

    @Test
    fun `different levels produce different nest layouts`() {
        for ((l1, l2) in listOf(1 to 2, 2 to 3, 5 to 6, 1 to 42)) {
            assertNotEquals(
                "Уровни $l1 и $l2 должны давать разные раскладки гнёзд",
                layoutDescriptor(Game(l1)), layoutDescriptor(Game(l2))
            )
        }
    }

    @Test
    fun `ants per color match sugar pixels of that color`() {
        for (level in listOf(1, 2, 5, 42)) {
            val game = Game(level)
            val sugarByColor = IntArray(levelPalette.size)
            for (row in game.grid) for (v in row) if (v >= 0) sugarByColor[v]++
            val antsByColor = IntArray(levelPalette.size)
            var total = 0
            for (col in game.columns) for (nest in col) {
                antsByColor[nest.colorIndex] += nest.antsTotal
                total += nest.antsTotal
                assertTrue(
                    "Размер гнезда ${nest.antsTotal} вне диапазона 1..${Game.MAX_NEST_ANTS}",
                    nest.antsTotal in 1..Game.MAX_NEST_ANTS
                )
            }
            for (c in sugarByColor.indices) {
                assertEquals(
                    "Запас муравьёв цвета $c на уровне $level должен точно равняться " +
                        "числу сахарин этого цвета (docs/gdd.md → Баланс уровня)",
                    sugarByColor[c], antsByColor[c]
                )
            }
            assertEquals("Суммарный запас должен равняться sugarLeft", total, game.sugarLeft)
        }
    }

    @Test
    fun `links exist only from level 2 and stay within top rows`() {
        // Уровень 1: связок нет вообще (setupLinks выходит при levelNumber < 2).
        for (nest in Game(1).columns.flatten()) {
            assertEquals("На уровне 1 все гнёзда должны быть одиночными", -1, nest.linkId)
        }
        // 12 и 25 — фактически проверяют ветку coerceAtMost(5): формула
        // 1 + (level - 2) / 2 без зажима дала бы 6 и 12 связок.
        for (level in listOf(2, 4, 5, 9, 12, 25)) {
            val game = Game(level)
            val targetLinks = (1 + (level - 2) / 2).coerceAtMost(5)
            val positionsByLink = HashMap<Int, MutableList<Pair<Int, Int>>>()
            for ((c, col) in game.columns.withIndex()) {
                for ((r, nest) in col.withIndex()) {
                    if (nest.linkId >= 0) {
                        positionsByLink.getOrPut(nest.linkId) { mutableListOf() }.add(c to r)
                    }
                }
            }
            assertTrue(
                "Уровень $level: связок ${positionsByLink.size} больше цели $targetLinks",
                positionsByLink.size <= targetLinks
            )
            for ((id, positions) in positionsByLink) {
                assertTrue(
                    "Уровень $level, связка $id: размер ${positions.size} вне 2..3",
                    positions.size in 2..3
                )
                for ((_, r) in positions) {
                    assertTrue(
                        "Уровень $level, связка $id: гнездо в row $r ниже " +
                            "VISIBLE+2=${Game.VISIBLE + 2} — партнёры выбираются только из верхних рядов",
                        r < Game.VISIBLE + 2
                    )
                }
            }
        }
    }
}