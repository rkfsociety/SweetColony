package com.rkfsociety.sweetcolony

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** Точка сетки уровня. y=0 — ряд ямы, 1..H — картина, H+1 — коридор, H+2 — ряд панели. */
data class P(val x: Int, val y: Int)

/** Гнездо: цвет, запас муравьёв и таймер спавна. */
class Nest(val colorIndex: Int, val antsTotal: Int) {
    var antsLeft by mutableStateOf(antsTotal)
    var spawnAcc = 0.0
}

/**
 * Муравей: непрерывная позиция (в клетках, Float) — двигается плавно,
 * каждый кадр; путь — список целых клеток.
 */
class Ant(colorIndex: Int, x: Float, y: Float) {
    val colorIndex = colorIndex
    var x by mutableStateOf(x)
    var y by mutableStateOf(y)
    var carrying by mutableStateOf(false)
    var path: List<P> = emptyList()
    var stuck by mutableStateOf(false)
    var stuckVersion = -1
    var done = false
    val cell: P get() = P(x.roundToInt(), y.roundToInt())
}

/**
 * Состояние уровня. Вся анимация — по времени (dt в секундах), тик из
 * кадрового цикла (~60 Гц): муравьи движутся плавно.
 *
 * Раскладка (docs/gdd.md): яма сверху; картина из сахара; панель 6 ячеек;
 * поле 4×4 с гнёздами снизу (ставить только верхние); муравей несёт 1 сахар
 * своего цвета, сквозь сахар не проходит; победа — сахар кончился;
 * поражение — панель занята, а собирать нечего.
 */
class Game(val levelNumber: Int) {
    val grid: Array<IntArray> = Pictures.generate(levelNumber)
    val panel = mutableStateListOf<Nest?>(*Array<Nest?>(PANEL) { null })
    val columns = List(COLS) { mutableStateListOf<Nest>() }
    val ants = mutableStateListOf<Ant>()

    var sugarLeft by mutableStateOf(0)
        private set
    var won by mutableStateOf(false)
        private set
    var lost by mutableStateOf(false)
        private set

    private val queue = ArrayDeque<Nest>()
    private var tickCount = 0L
    private var gridVersion = 0

    init {
        setupNests()
    }

    private fun setupNests() {
        val counts = IntArray(levelPalette.size)
        for (row in grid) for (c in row) if (c >= 0) counts[c]++
        sugarLeft = counts.sum()
        val rnd = Random(levelNumber * 31L + 7)
        val minNest = 4
        val maxNest = if (sugarLeft > 350) 10 else 8
        val nests = mutableListOf<Nest>()
        for (color in counts.indices) {
            var n = counts[color]
            while (n > 0) {
                val size = when {
                    n <= maxNest -> n
                    n < minNest * 2 -> n / 2
                    else -> minNest + rnd.nextInt(maxNest - minNest + 1)
                }
                nests.add(Nest(color, size))
                n -= size
            }
        }
        nests.shuffle(rnd)
        queue.addAll(nests)
        refillColumns()
    }

    private fun refillColumns() {
        for (col in columns) {
            while (col.size < VISIBLE && queue.isNotEmpty()) col.addLast(queue.removeFirst())
        }
    }

    /** Поставить верхнее гнездо колонки на первую свободную ячейку панели. */
    fun placeTopNest(columnIndex: Int): Boolean {
        if (won || lost) return false
        val col = columns.getOrNull(columnIndex) ?: return false
        if (col.isEmpty()) return false
        val slot = panel.indexOfFirst { it == null }
        if (slot < 0) return false
        panel[slot] = col.removeFirst()
        refillColumns()
        Log.d(TAG, "placeTopNest(col=$columnIndex) -> panel slot $slot")
        return true
    }

    /** Шаг симуляции; dt — секунды с прошлого кадра. */
    fun tick(dt: Double) {
        if (won || lost) return
        tickCount++
        refillColumns()

        // спавн муравьёв из гнёзд — по одному раз в SPAWN_INTERVAL секунд
        for (i in 0 until PANEL) {
            val nest = panel[i] ?: continue
            if (nest.antsLeft > 0) {
                nest.spawnAcc += dt
                if (nest.spawnAcc >= SPAWN_INTERVAL) {
                    nest.spawnAcc -= SPAWN_INTERVAL
                    nest.antsLeft--
                    ants.add(Ant(nest.colorIndex, panelX(i).toFloat(), PANEL_Y.toFloat()))
                    if (nest.antsLeft == 0) panel[i] = null // гнездо иссякло и исчезает
                }
            }
        }

        for (ant in ants) stepAnt(ant, dt)
        ants.removeAll { it.done }

        if (sugarLeft == 0) {
            won = true
            return
        }
        val anyWorking = ants.any { !it.stuck }
        val panelFull = panel.all { it != null }
        val everythingSpent = panel.all { it == null } && columns.all { it.isEmpty() }
        if (sugarLeft > 0 &&
            ((panelFull && ants.isNotEmpty() && !anyWorking) || (everythingSpent && ants.isEmpty()))
        ) {
            lost = true
        }
    }

    private fun stepAnt(ant: Ant, dt: Double) {
        if (ant.stuck && ant.stuckVersion == gridVersion) return
        var dist = (SPEED * dt).toFloat()
        while (dist > 0) {
            if (ant.path.isEmpty()) {
                plan(ant)
                if (ant.path.isEmpty()) return // стоит (stuck) или только что сдал сахар
            }
            val next = ant.path.first()
            val dx = next.x - ant.x
            val dy = next.y - ant.y
            val d = abs(dx) + abs(dy)
            if (d <= 1e-6f) {
                // встали ровно в клетку next: событие клетки
                ant.path = ant.path.drop(1)
                onCellReached(ant, next)
                if (ant.done) return
                continue
            }
            val step = min(dist, d)
            ant.x += dx / d * step
            ant.y += dy / d * step
            dist -= step
            if (step >= d - 1e-6f) {
                ant.x = next.x.toFloat()
                ant.y = next.y.toFloat()
                ant.path = ant.path.drop(1)
                onCellReached(ant, next)
                if (ant.done) return
            }
        }
    }

    /** Событие входа в клетку: подбор сахара или сдача в яму. */
    private fun onCellReached(ant: Ant, cell: P) {
        if (!ant.carrying && cell.y in 1..H && grid[cell.y - 1][cell.x] == ant.colorIndex) {
            grid[cell.y - 1][cell.x] = -1
            sugarLeft--
            gridVersion++
            ant.carrying = true
            ant.path = emptyList()
        }
        if (ant.carrying && cell.y == 0) {
            ant.done = true // упал в яму
        }
    }

    private fun plan(ant: Ant) {
        if (ant.carrying) {
            val pit = pitXs().mapTo(HashSet()) { P(it, 0) }
            ant.path = bfs(ant.cell, pit) ?: run {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
        } else {
            val targets = sugarCellsOf(ant.colorIndex)
            if (targets.isEmpty()) {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
            ant.path = bfs(ant.cell, targets) ?: run {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
        }
        ant.stuck = false
        ant.stuckVersion = -1
    }

    private fun sugarCellsOf(colorIndex: Int): Set<P> {
        val out = HashSet<P>()
        for (y in 0 until H) for (x in 0 until W) {
            if (grid[y][x] == colorIndex) out.add(P(x, y + 1))
        }
        return out
    }

    private fun walkable(p: P): Boolean = when {
        p.x < 0 || p.x >= W || p.y < 0 || p.y > PANEL_Y -> false
        p.y == 0 -> p.x in pitXs()                  // ряд ямы
        p.y <= H -> grid[p.y - 1][p.x] == -1        // картина: пустые клетки
        else -> true                                 // коридор и ряд панели
    }

    /** BFS: кратчайший путь от start к ближайшей из targets (сахар — только как финал). */
    private fun bfs(start: P, targets: Set<P>): List<P>? {
        if (start in targets) return emptyList()
        val prev = HashMap<P, P>()
        val visited = HashSet<P>()
        visited.add(start)
        val q = ArrayDeque<P>()
        q.add(start)
        val dirs = listOf(P(1, 0), P(-1, 0), P(0, 1), P(0, -1))
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (d in dirs) {
                val n = P(cur.x + d.x, cur.y + d.y)
                if (n in visited) continue
                if (!walkable(n) && n !in targets) continue
                visited.add(n)
                prev[n] = cur
                if (n in targets) {
                    val path = ArrayList<P>()
                    path.add(n)
                    var c = cur
                    while (c != start) {
                        path.add(c)
                        c = prev[c]!!
                    }
                    path.reverse()
                    return path
                }
                q.add(n)
            }
        }
        return null
    }

    companion object {
        const val TAG = "SweetColony"
        const val W = Pictures.W
        const val H = Pictures.H
        const val PIT_W = 12
        const val PIT_X0 = (W - PIT_W) / 2
        const val PIT_X1 = PIT_X0 + PIT_W - 1
        const val CORRIDOR_Y = H + 1
        const val PANEL_Y = H + 2
        const val PANEL = 6
        const val COLS = 4
        const val VISIBLE = 4
        const val SPEED = 11.0          // клеток в секунду
        const val SPAWN_INTERVAL = 0.45 // секунд между выходами муравьёв из гнезда

        fun panelX(i: Int) = ((i + 0.5) * W / PANEL).toInt().coerceIn(0, W - 1)
        fun pitXs(): IntRange = PIT_X0..PIT_X1
    }
}
