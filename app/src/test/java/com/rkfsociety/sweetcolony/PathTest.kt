package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-юнит-тесты детерминизма движения муравьёв: BFS-планирование пути
 * (Game.bfs, plan) должно давать идентичные траектории при одинаковых
 * действиях игрока и одинаковых dt — перезапуск уровня не меняет картину
 * и буфер, значит и поведение должно воспроизводиться (AGENTS.md → Соглашения кода).
 */
class PathTest {

    /** Снимок полного состояния: сахар, исход, сетка, все муравьи с путями. */
    private fun snapshot(game: Game): String = buildString {
        append(game.sugarLeft); append('|')
        append(game.won); append(game.lost); append('|')
        append(game.grid.contentDeepToString()); append('|')
        append(
            game.ants.joinToString(";") { ant ->
                "ant(color=${ant.colorIndex}, pos=${ant.x},${ant.y}) carrying=${ant.carrying} " +
                    "stuck=${ant.stuck} path=${ant.path.joinToString(",") { "${it.x}:${it.y}" }}"
            }
        )
    }

    /** Детерминированный сценарий: поставить верхние гнёзда всех колонок и прогнать тики. */
    private fun simulate(level: Int): Game {
        val game = Game(level)
        for (c in 0 until Game.COLS) game.placeTopNest(c)
        val dt = 1.0 / 60.0
        repeat(300) {
            if (!game.won && !game.lost) game.tick(dt)
        }
        return game
    }

    @Test
    fun `identical actions produce identical paths and outcome`() {
        for (level in listOf(1, 5)) {
            val a = simulate(level)
            val b = simulate(level)
            assertEquals(
                "Поведение уровня $level должно воспроизводиться при одинаковых действиях",
                snapshot(a), snapshot(b)
            )
            // Непустота проверки: симуляция должна реально что-то разобрать.
            assertTrue(
                "Уровень $level: сахар должен убавиться или уровень завершиться",
                a.sugarLeft < Game(level).sugarLeft || a.won || a.lost
            )
        }
    }

    @Test
    fun `simulation is stable across repeated runs`() {
        val runs = List(3) { simulate(2) }
        assertEquals(
            "Три прогона уровня 2 должны совпадать полностью",
            snapshot(runs[0]), snapshot(runs[1])
        )
        assertEquals(
            "Три прогона уровня 2 должны совпадать полностью",
            snapshot(runs[1]), snapshot(runs[2])
        )
    }
}