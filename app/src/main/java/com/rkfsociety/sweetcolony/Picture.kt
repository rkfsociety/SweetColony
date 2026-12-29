package com.rkfsociety.sweetcolony

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Процедурная генерация картины уровня: пиксель-арт с узнаваемым мотивом
 * на мелкой сетке. Детерминировано по номеру уровня.
 *
 * Каждая клетка: -1 (пусто) или индекс цвета из levelPalette.
 * Мотив рисуется в нормализованных координатах (nx, ny от -1 до 1);
 * контур = заполненная клетка, у которой есть пустой сосед.
 */
object Pictures {
    const val W = 100
    const val H = 124

    /** 0 — пусто, 1 — тело мотива, 2 — акцент. */
    private typealias ShapeFn = (Double, Double) -> Int

    fun generate(levelNumber: Int): Array<IntArray> {
        val rnd = Random(levelNumber * 1_000_003L)
        val grid = Array(H) { IntArray(W) { -1 } }

        // Палитра уровня: контур, слои заливки (растут с уровнем) и акцент
        val colors = levelPalette.indices.shuffled(rnd)
        val cOut = colors[0]
        val cFill = colors[1]
        val cAcc = colors[2]
        val cMid = colors[3]
        val cCore = colors[4]

        // Стабильная привязка мотива к номеру уровня: позиция в ФИКСИРОВАННОМ
        // списке motifs по модулю длины списка, а не rnd.nextInt(motifs.size).
        // Свойство: для любого роста списка путей новые мотивы добавляются в
        // конец и НЕ перетасовывают картины уже опубликованных уровней — при
        // уровне L <= motifs.size индекс всегда L - 1 (поскольку L - 1 < size
        // при любом size >= L). Инцидент CI-run 51990753915: добавление
        // 14-го мотива «подкова» изменило знаменатель nextInt и переставило
        // назначение motiv<->уровень, из-за чего уровень 1 получил вырожденную
        // конфигурацию и перестал убираться (регрессия SimulationDeterminismTest).
        // rnd после этого вызова больше не используется, так что удаление
        // nextInt(...) не сдвигает другие детерминированные выборки: палитра
        // (выше) шифлится тем же seed'ом Random(levelNumber * 1_000_003L).
        val shape = motifs[(levelNumber - 1) % motifs.size]
        // Масштаб растёт с номером уровня: от ~18.0 (уровень 1) до ~42.0 (уровень 25+),
        // что даёт до 4× больше сахара на старших уровнях при сохранении коридора по краям.
        val progress = ((levelNumber - 1).coerceIn(0, 24)) / 24.0
        val s = 18.0 + progress * 24.0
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

        // Расстояние каждой заполненной клетки до границы мотива (для слоёв раскраски)
        val dist = Array(H) { IntArray(W) }
        val queue = ArrayDeque<P>()
        val dirs = arrayOf(P(1, 0), P(-1, 0), P(0, 1), P(0, -1))
        for (y in 0 until H) for (x in 0 until W) {
            if (!solid[y][x]) continue
            val isEdge = dirs.any { d ->
                val nx = x + d.x; val ny = y + d.y
                nx !in 0 until W || ny !in 0 until H || !solid[ny][nx]
            }
            if (isEdge) {
                dist[y][x] = 1
                queue.addLast(P(x, y))
            }
        }
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val nextDist = dist[cur.y][cur.x] + 1
            for (d in dirs) {
                val nx = cur.x + d.x; val ny = cur.y + d.y
                if (nx in 0 until W && ny in 0 until H && solid[ny][nx] && dist[ny][nx] == 0) {
                    dist[ny][nx] = nextDist
                    queue.addLast(P(nx, ny))
                }
            }
        }

        val layers = when {
            levelNumber >= 7 -> 3
            levelNumber >= 3 -> 2
            else -> 1
        }

        val midDist = (s * 0.30).toInt().coerceAtLeast(4)
        val coreDist = (s * 0.55).toInt().coerceAtLeast(7)

        // Раскраска: акцент поверх, контур по границе, внутри 1–3 слоя заливки
        for (y in 0 until H) for (x in 0 until W) {
            if (!solid[y][x]) continue
            val d = dist[y][x]
            grid[y][x] = when {
                accent[y][x] -> cAcc
                d == 1 -> cOut
                layers >= 3 && d >= coreDist -> cCore
                layers >= 2 && d >= midDist -> cMid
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

    private fun lollipop(nx: Double, ny: Double): Int {
        // Круглая конфета с акцентным кольцом-«завитком» на палочке
        val dy = ny + 0.38
        val r2 = nx * nx + dy * dy
        if (r2 <= 0.45 * 0.45) {
            val r = sqrt(r2)
            if (r <= 0.14 || (r >= 0.24 && r <= 0.34)) return 2 // сердцевина и кольцо — акцент
            return 1
        }
        if (abs(nx) <= 0.07 && ny >= 0.07 && ny <= 0.9) return 1 // палочка
        return 0
    }

    private fun butterfly(nx: Double, ny: Double): Int {
        // Бабочка: акцентное тело по центру и две пары крыльев
        val ax = abs(nx)
        if (ax <= 0.08 && ny > -0.55 && ny <= 0.7) return 2 // тело — акцент
        if ((ax - 0.42) * (ax - 0.42) / (0.4 * 0.4) + (ny + 0.38) * (ny + 0.38) / (0.4 * 0.4) <= 1) return 1 // верхние крылья
        if ((ax - 0.32) * (ax - 0.32) / (0.3 * 0.3) + (ny - 0.35) * (ny - 0.35) / (0.34 * 0.34) <= 1) return 1 // нижние крылья
        return 0
    }

    private fun horseshoe(nx: Double, ny: Double): Int {
        // Подкова (символ удачи): П-образная дуга с зазором между рогами
        val outer = nx * nx / (0.72 * 0.72) + ny * ny / (0.85 * 0.85)
        val inner = nx * nx / (0.46 * 0.46) + ny * ny / (0.59 * 0.59)
        if (outer <= 1 && inner > 1 && ny <= 0.35) return 2 // зазор между рогами — акцент
        if (outer <= 1 && inner > 1 && ny <= 0.8) return 1 // ножки подковы
        return 0
    }

    private val motifs: List<ShapeFn> = listOf(
        ::heart, ::star, ::mushroom, ::flower, ::house,
        ::fish, ::tree, ::smiley, ::diamond, ::apple, ::cat, ::lollipop, ::butterfly,
        ::horseshoe,
    )
}
