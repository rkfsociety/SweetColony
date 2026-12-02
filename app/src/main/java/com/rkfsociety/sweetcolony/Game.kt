package com.rkfsociety.sweetcolony

import kotlin.random.Random

/** Точка расширенной сетки уровня. y=0 — ряд ямы, 1..H — картина, H+1 — коридор, H+2 — ряд панели. */
data class P(val x: Int, val y: Int)

/** Гнездо: цвет и запас муравьёв. */
class Nest(val colorIndex: Int, val antsTotal: Int) {
    var antsLeft: Int = antsTotal
}

/** Муравей: позиция, несёт ли сахар, текущий путь. */
class Ant(val colorIndex: Int, var x: Int, var y: Int) {
    var carrying = false
    var path: List<P> = emptyList()
    var stuck = false
    var done = false
    val p: P get() = P(x, y)
}

/**
 * Состояние уровня (M1). Вся логика — чистые шаги tick(), UI только рисует.
 *
 * Раскладка (по docs/gdd.md): яма сверху над картиной; картина из сахара;
 * панель 6 ячеек под картиной; гнёзда приходят снизу в поле 4×4,
 * ставить можно только верхние; 1 муравей несёт 1 сахар своего цвета;
 * сквозь сахар проходить нельзя; победа — сахар кончился; поражение —
 * панель занята, а муравьям нечего собирать.
 */
class Game(val levelNumber: Int) {
    val grid: Array<IntArray> = Pictures.generate(levelNumber)
    val panel = arrayOfNulls<Nest>(PANEL)
    val columns = Array(COLS) { ArrayDeque<Nest>() }
    val ants = mutableListOf<Ant>()

    var sugarLeft = 0
        private set
    var won = false
        private set
    var lost = false
        private set

    private val queue = ArrayDeque<Nest>()
    private var tickCount = 0L

    init {
        setupNests()
    }

    private fun setupNests() {
        val counts = IntArray(levelPalette.size)
        for (row in grid) for (c in row) if (c >= 0) counts[c]++
        sugarLeft = counts.sum()
        val rnd = Random(levelNumber * 31L + 7)
        val nests = mutableListOf<Nest>()
        for (color in counts.indices) {
            var n = counts[color]
            while (n > 0) {
                val size = if (n <= 5) n else 2 + rnd.nextInt(4) // 2..5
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
        return true
    }

    fun tick() {
        if (won || lost) return
        tickCount++
        refillColumns()

        // спавн муравьёв из гнёзд — по одному
        for (i in 0 until PANEL) {
            val nest = panel[i] ?: continue
            if (nest.antsLeft > 0 && (tickCount + i * 3L) % 7L == 0L) {
                nest.antsLeft--
                ants.add(Ant(nest.colorIndex, panelX(i), PANEL_Y))
                if (nest.antsLeft == 0) panel[i] = null // гнездо иссякло и исчезает
            }
        }

        for (ant in ants) stepAnt(ant)
        ants.removeAll { it.done }

        if (sugarLeft == 0) {
            won = true
            return
        }
        // поражение: продвинуться нечем
        val anyWorking = ants.any { !it.stuck }
        val panelFull = panel.all { it != null }
        val everythingSpent = panel.all { it == null } && columns.all { it.isEmpty() }
        if (sugarLeft > 0 &&
            ((panelFull && ants.isNotEmpty() && !anyWorking) || (everythingSpent && ants.isEmpty()))
        ) {
            lost = true
        }
    }

    private fun stepAnt(ant: Ant) {
        if (ant.path.isEmpty()) {
            if (ant.carrying) {
                val pit = pitXs().mapTo(HashSet()) { P(it, 0) }
                ant.path = bfs(ant.p, pit) ?: run { ant.stuck = true; return }
            } else {
                val targets = sugarCellsOf(ant.colorIndex)
                if (targets.isEmpty()) { ant.stuck = true; return }
                ant.path = bfs(ant.p, targets) ?: run { ant.stuck = true; return }
            }
            ant.stuck = false
        }
        val next = ant.path.first()
        ant.path = ant.path.drop(1)
        ant.x = next.x
        ant.y = next.y

        // подбор сахара: шаг в клетку сахара своего цвета
        if (!ant.carrying && next.y in 1..H && grid[next.y - 1][next.x] == ant.colorIndex) {
            grid[next.y - 1][next.x] = -1
            sugarLeft--
            ant.carrying = true
            ant.path = emptyList()
        }
        // доставка в яму: муравей падает и исчезает
        if (ant.carrying && next.y == 0) ant.done = true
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
        const val W = Pictures.W
        const val H = Pictures.H
        const val PIT_X0 = 4
        const val PIT_X1 = 9
        const val CORRIDOR_Y = H + 1
        const val PANEL_Y = H + 2
        const val PANEL = 6
        const val COLS = 4
        const val VISIBLE = 4

        fun panelX(i: Int) = 2 + i * 2
        fun pitXs(): IntRange = PIT_X0..PIT_X1
    }
}
