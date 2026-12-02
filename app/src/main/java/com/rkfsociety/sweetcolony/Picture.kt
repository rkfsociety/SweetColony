package com.rkfsociety.sweetcolony

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Процедурная генерация картины уровня: пиксель-арт с узнаваемым мотивом.
 * Детерминировано по номеру уровня — перезапуск не меняет картину.
 *
 * Каждая клетка: -1 (пусто) или индекс цвета из levelPalette.
 * Мотив рисуется в нормализованных координатах (nx, ny от -1 до 1);
 * контур = заполненная клетка, у которой есть пустой сосед.
 */
object Pictures {
    const val W = 14
    const val H = 18

    /** 0 — пусто, 1 — тело мотива, 2 — акцент. */
    private typealias ShapeFn = (Double, Double) -> Int

    fun generate(levelNumber: Int): Array<IntArray> {
        val rnd = Random(levelNumber * 1_000_003L)
        val grid = Array(H) { IntArray(W) { -1 } }

        // 3 разных цвета из палитры: контур, заливка, акцент
        val colors = (0..5).shuffled(rnd)
        val cOut = colors[0]; val cFill = colors[1]; val cAcc = colors[2]

        val shape = motifs[rnd.nextInt(motifs.size)]
        val s = 6.0 // масштаб: мотив ~12x12 клеток по центру
        val cx = (W - 1) / 2.0
        val cy = (H - 1) / 2.0

        val solid = Array(H) { BooleanArray(W) }
        val accent = Array(H) { BooleanArray(W) }
        for (y in 0 until H) for (x in 0 until W) {
            val v = shape((x - cx) / s, (y - cy) / s)
            if (v > 0) {
                solid[y][x] = true
                accent[y][x] = v == 2
            }
        }
        // раскраска: контур по границе, внутри заливка, акцент поверх
        for (y in 0 until H) for (x in 0 until W) {
            if (!solid[y][x]) continue
            val edge = listOf(P(x + 1, y), P(x - 1, y), P(x, y + 1), P(x, y - 1))
                .any { it.x !in 0 until W || it.y !in 0 until H || !solid[it.y][it.x] }
            grid[y][x] = when {
                accent[y][x] -> cAcc
                edge -> cOut
                else -> cFill
            }
        }
        return grid
    }

    // ---------- Мотивы ----------

    private fun heart(nx: Double, ny: Double): Int {
        val x = nx * 1.35
        val y = -ny * 1.15 + 0.12
        val v = x * x + y * y - 1.0
        return if (v * v * v - x * x * y * y * y <= 0) 1 else 0
    }

    private val starPts: List<Pair<Double, Double>> = buildList {
        for (i in 0..9) {
            val r = if (i % 2 == 0) 1.05 else 0.45
            val a = -PI / 2 + i * PI / 5
            add(r * cos(a) to r * sin(a))
        }
    }

    private fun star(nx: Double, ny: Double): Int {
        // лучевой тест even-odd
        var inside = false
        var j = starPts.size - 1
        for (i in starPts.indices) {
            val (xi, yi) = starPts[i]; val (xj, yj) = starPts[j]
            if ((yi > ny) != (yj > ny) &&
                nx < (xj - xi) * (ny - yi) / (yj - yi) + xi
            ) inside = !inside
            j = i
        }
        return if (inside) 1 else 0
    }

    private fun mushroom(nx: Double, ny: Double): Int {
        val cap = nx * nx / (0.85 * 0.85) + (ny + 0.3) * (ny + 0.3) / (0.5 * 0.5) <= 1.0 && ny <= 0.0
        if (cap) {
            val dotA = abs(nx + 0.35) < 0.13 && ny > -0.6 && ny < -0.3
            val dotB = abs(nx - 0.3) < 0.13 && ny > -0.35 && ny < -0.05
            if (dotA || dotB) return 2
            return 1
        }
        if (abs(nx) <= 0.22 && ny > 0.0 && ny < 0.85) return 1
        return 0
    }

    private fun flower(nx: Double, ny: Double): Int {
        val cy = -0.15
        val d = (nx * nx + (ny - cy) * (ny - cy))
        if (d <= 0.22 * 0.22) return 2 // сердцевина
        for (k in 0..4) {
            val a = k * 2 * PI / 5
            val dx = 0.55 * cos(a); val dy = 0.55 * sin(a)
            if ((nx - dx) * (nx - dx) + (ny - cy - dy) * (ny - cy - dy) <= 0.26 * 0.26) return 1
        }
        if (abs(nx) <= 0.07 && ny > 0.3 && ny < 0.95) return 1 // стебель
        if ((nx + 0.25) * (nx + 0.25) / (0.2 * 0.2) + (ny - 0.55) * (ny - 0.55) / (0.09 * 0.09) <= 1) return 1
        return 0
    }

    private fun house(nx: Double, ny: Double): Int {
        if (abs(nx) <= 0.16 && ny > 0.3 && ny <= 0.78) return 2 // дверь
        if (ny > -0.05 && ny <= 0.78 && abs(nx) <= 0.62) return 1 // стены
        if (ny > -0.85 && ny <= -0.05 && abs(nx) <= (ny + 0.85) * 0.95 / 0.8) return 1 // крыша
        return 0
    }

    private fun fish(nx: Double, ny: Double): Int {
        if ((nx + 0.35) * (nx + 0.35) + (ny + 0.08) * (ny + 0.08) <= 0.06) return 2 // глаз
        if ((nx + 0.12) * (nx + 0.12) / (0.7 * 0.7) + ny * ny / (0.42 * 0.42) <= 1) return 1
        if (nx > 0.62 && nx < 0.95 && abs(ny) <= (0.95 - nx) / 0.33 * 0.42) return 1 // хвост
        return 0
    }

    private fun tree(nx: Double, ny: Double): Int {
        if (abs(nx) <= 0.13 && ny > 0.3 && ny < 0.85) return 2 // ствол
        if (ny > -0.9 && ny <= 0.3 && abs(nx) <= 0.8 * (ny + 0.9) / 1.2) return 1
        return 0
    }

    private fun smiley(nx: Double, ny: Double): Int {
        if (nx * nx + ny * ny > 0.92 * 0.92) return 0
        if ((abs(nx) - 0.3) * (abs(nx) - 0.3) + (ny + 0.22) * (ny + 0.22) <= 0.035) return 2
        if (ny > 0.2 && ny < 0.45 && (nx * nx) / (0.5 * 0.5) + ((ny - 0.05) * (ny - 0.05)) / (0.45 * 0.45) <= 1) return 2
        return 1
    }

    private fun diamond(nx: Double, ny: Double): Int {
        if (abs(nx) <= 0.35 && ny > -0.45 && ny < -0.05) return 2 // грань
        if (abs(nx) / 0.85 + abs(ny) / 0.95 <= 1) return 1
        return 0
    }

    private fun apple(nx: Double, ny: Double): Int {
        if (abs(nx) <= 0.07 && ny > -0.9 && ny < -0.45) return 2 // черенок
        if ((nx - 0.28) * (nx - 0.28) / (0.22 * 0.22) + (ny + 0.62) * (ny + 0.62) / (0.10 * 0.10) <= 1) return 2
        if (nx * nx / (0.72 * 0.72) + (ny - 0.05) * (ny - 0.05) / (0.68 * 0.68) <= 1) return 1
        return 0
    }

    private fun cat(nx: Double, ny: Double): Int {
        if ((abs(nx) - 0.3) * (abs(nx) - 0.3) + (ny - 0.02) * (ny - 0.02) <= 0.02) return 2 // глаза
        if (abs(nx) <= 0.07 && abs(ny - 0.3) <= 0.06) return 2 // нос
        if (nx * nx + (ny - 0.1) * (ny - 0.1) <= 0.64) return 1 // голова
        // уши
        if (ny > -0.95 && ny <= -0.45 && abs(abs(nx) - 0.42) <= (ny + 0.95) / 0.5 * 0.25) return 1
        return 0
    }

    private val motifs: List<ShapeFn> = listOf(
        ::heart, ::star, ::mushroom, ::flower, ::house,
        ::fish, ::tree, ::smiley, ::diamond, ::apple, ::cat,
    )
}
