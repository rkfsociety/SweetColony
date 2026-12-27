package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-юнит-тест детерминизма полной симуляции уровня: два независимых
 * экземпляра `Game` одного уровня, прогнанные одинаковой последовательностью
 * тиков и одной стратегией установки гнёзд, должны давать идентичную историю
 * `sugarLeft` и идентичный исход.
 *
 * Это регрессионная защита кэша целей поиска сахара в `Game.kt`
 * (`sugarTargetsOf`, ключ — `gridVersion`): ошибочный кэш (утечка состояния
 * между экземплярами, устаревшие данные после уборки сахара) привёл бы к
 * расхождению второго прогона с первым. Стратегия установки та же, что в
 * `GameInvariantsTest`: ставим верхние гнёзда всех колонок.
 */
class SimulationDeterminismTest {

    /** Прогон уровня до победы/поражения или ограничения тиков; возвращает историю сахара и исход. */
    private fun simulate(level: Int): List<Int> {
        val game = Game(level)
        val dt = 1.0 / 60.0
        val sugarHistory = mutableListOf<Int>()
        var guard = 0
        while (!game.won && !game.lost && guard < 8000) {
            for (c in 0 until Game.COLS) game.placeTopNest(c)
            game.tick(dt)
            sugarHistory.add(game.sugarLeft)
            guard++
        }
        sugarHistory.add(game.sugarLeft)
        sugarHistory.add(if (game.won) 1 else 0)
        sugarHistory.add(if (game.lost) 1 else 0)
        return sugarHistory
    }

    @Test
    fun `two runs of the same level produce identical simulation`() {
        for (level in 1..13) {
            val a = simulate(level)
            val b = simulate(level)
            assertEquals(
                "Уровень $level: история симуляции двух прогонов должна совпадать",
                a, b
            )
        }
    }

    @Test
    fun `simulation actually carries sugar out`() {
        // Без убора сахара тест не проверял бы ни кэш, ни перепланирование:
        // убеждаемся, что симуляция реально снижает sugarLeft на КАЖДОМ уровне.
        // Диагностическое сообщение (уровень, стартовый/итоговый сахар, исход,
        // число тиков) нужно для точной локализации вырожденных конфигураций:
        // рост списка мотивов в Pictures.motifs меняет nextInt(motifs.size) и
        // перетасовывает назначение motiv<->уровень (инцидент CI-run 51990753915,
        // HEAD fce47cfc: уровень 1 перестал убираться после добавления 14-го
        // мотива «подкова»). Только диагностика — механики не меняются.
        for (level in 1..14) {
            val game = Game(level)
            val initialSugar = game.sugarLeft
            val dt = 1.0 / 60.0
            var guard = 0
            while (!game.won && !game.lost && guard < 8000) {
                for (c in 0 until Game.COLS) game.placeTopNest(c)
                game.tick(dt)
                guard++
            }
            assertTrue(
                "Уровень $level: симуляция должна выносить сахар: " +
                    "sugarLeft $initialSugar -> ${game.sugarLeft}, " +
                    "_ticks=$guard, won=${game.won}, lost=${game.lost}",
                game.sugarLeft < initialSugar
            )
        }
    }
}
