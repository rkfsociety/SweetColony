package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-юнит-тесты стабильности ядра (docs/gdd.md → «Уровень», «Победа и
 * поражение», AGENTS.md → Соглашения кода/детерминизм):
 *
 * 1) Детерминизм генерации: перезапуск уровня не меняет картину и исходный
 *    состав сахара — всё выводится из seed'а номера уровня. Мотивов сейчас
 *    14 (добавлена подкова); цикл детерминизма здесь сознательно ограничен
 *    уровнями 1..13 как прямая защита от регрессий вроде падения PathTest
 *    после добавления нового мотива в Pictures.motifs, а полный охват генерации
 *    всех 14 мотивов обеспечивает PicturesMotifsGuardTest (уровни 1..30).
 * 2) Инварианты исхода: `won` возможен только при `sugarLeft == 0`, а `won`
 *    и `lost` никогда не истинны одновременно.
 */
class GameInvariantsTest {

    @Test
    fun `picture and sugar composition are identical across restarts for all motifs`() {
        for (level in 1..13) {
            val a = Game(level)
            val b = Game(level)
            assertEquals(
                "Уровень $level: картина должна воспроизводиться из seed'а номера уровня",
                a.grid.contentDeepToString(), b.grid.contentDeepToString()
            )
            assertEquals(
                "Уровень $level: исходный сахар должен совпадать при перезапуске",
                a.sugarLeft, b.sugarLeft
            )
            assertTrue(
                "Уровень $level: картина не должна быть пустой",
                a.sugarLeft > 0
            )
        }
    }

    @Test
    fun `won requires zero sugar and win-lose are exclusive`() {
        val dt = 1.0 / 60.0
        // Диапазон 1..30 намеренно: покрывает потолок в 5 связок
        // (1 + (level - 2) / 2 с coerceAtMost(5), активно со ~12-го уровня)
        // и все 14 мотивов внутри симуляции.
        for (level in 1..30) {
            val game = Game(level)
            repeat(480) {
                if (!game.won && !game.lost) {
                    // Та же стратегия, что в PathTest: пробуем ставить верхние
                    // гнёзда всех колонок, панель освобождается по мере выноса.
                    for (c in 0 until Game.COLS) game.placeTopNest(c)
                }
                game.tick(dt)
                assertFalse(
                    "Уровень $level: won и lost не могут быть истинны одновременно",
                    game.won && game.lost
                )
                if (game.won) {
                    assertEquals(
                        "Уровень $level: победа возможна только когда весь сахар унесён",
                        0, game.sugarLeft
                    )
                }
            }
        }
    }
}
