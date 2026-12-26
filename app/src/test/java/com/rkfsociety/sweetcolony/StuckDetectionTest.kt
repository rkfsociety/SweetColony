package com.rkfsociety.sweetcolony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Юнит-тест детекта застревания муравьёв (`Ant.stuck`): логика, на которой
 * в UI рисуется серое «кольцо ожидания» застрявшего муравья (см. `Field`
 * в `LevelScreen.kt` и docs/gdd.md, раздел «Реализовано вне milestones»).
 * Симуляция выполняется на JVM без Android-зависимостей — как в [PathTest].
 */
class StuckDetectionTest {

    @Test
    fun `ant enclosed by foreign sugar becomes stuck and stays put`() {
        val game = Game(1)
        val ax = 5
        val ay = 5
        val wall = 1 // цвет «стены», гарантированно отличный от цвета муравья (0)

        // Заполняем клетку муравья и всех её соседей чужим сахаром:
        // план пути Impossible — ни цели, ни проходимых смежных клеток.
        game.grid[ay - 1][ax] = wall       // собственная клетка (не цель поиска)
        game.grid[ay - 2][ax] = wall       // сверху
        game.grid[ay][ax] = wall           // снизу
        game.grid[ay - 1][ax - 1] = wall   // слева
        game.grid[ay - 1][ax + 1] = wall   // справа

        val ant = Ant(0, ax.toFloat(), ay.toFloat())
        game.ants.add(ant)
        game.tick(1.0 / 60.0)

        assertTrue("Муравей в глухом тупике должен быть помечен stuck", ant.stuck)
        assertEquals(ax, ant.x.toInt())
        assertEquals(ay, ant.y.toInt())

        // Повторный тик не двигает застрявшего муравья (stuckVersion кэширует вердикт).
        game.tick(1.0 / 60.0)
        assertEquals(ax, ant.x.toInt())
        assertEquals(ay, ant.y.toInt())
        assertTrue(ant.stuck)
    }
}
