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

/** Точка сетки уровня. y=0 — ряд ямы, 1..H — картина, H+1 — коридор/выход сверху гнёзд. */
data class P(val x: Int, val y: Int)

/** Гнездо: цвет, запас муравьёв, таймер спавна и id связки (-1 если одиночное). */
class Nest(val colorIndex: Int, val antsTotal: Int, var linkId: Int = -1) {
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
class Game(
    val levelNumber: Int,
    private val onPitDrop: () -> Unit = {},
) {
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

    private var tickCount = 0L
    private var gridVersion = 0
    private val reachableByColor = IntArray(levelPalette.size)
    private var reachableVersion = -1
    private var layoutVersion = 0
    private var cachedAnyCanPlaceVersion = -1
    private var cachedAnyCanPlace = false
    private var sugarTargetsVersion = -1
    private val sugarTargetsByColor = Array(levelPalette.size) { emptySet<P>() }
    private val pitTargets: Set<P> = pitXs().mapTo(HashSet()) { P(it, 0) }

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
                val cap = min(n, MAX_NEST_ANTS)
                val size = if (n <= 5) n else rnd.nextInt(1, cap + 1)
                nests.add(Nest(color, size))
                n -= size
            }
        }
        nests.shuffle(rnd)
        for (idx in nests.indices) {
            columns[idx % COLS].add(nests[idx])
        }
        promoteReachableColorsToTop()
        setupLinks(rnd)
    }

    /**
     * Валидация играбельности раскладки буфера (project-precedent — откат
     * нерешаемых связок в [setupLinks]/[isBufferSolvable]). В нетронутой
     * картине цвет может существовать только во внутренних клетках, целиком
     * окружённых чужим сахаром (например, акцент «глаз» у мотива «рыба»,
     * Picture.kt fish(): единственная область со значением 2, вписана внутрь
     * тела мотива): такой сахар недостижим, пока не разобран окружающий. Если
     * верхние гнёзда всех колонок — такого цвета, условие поражения в [tick]
     * (панель полна, ставить нечего, спавнить нечего) срабатывает преждевременно,
     * ещё до первого муравья (инцидент: уровень 6, мотив «рыба»:
     * sugarLeft 566->566, ticks=3, lost=true).
     *
     * Коррекция: до создания связок поднимаем в верхнюю позицию каждой колонки
     * гнездо достижимого цвета — сначала из своей колонки, иначе из общего
     * остатка. Вызов до [setupLinks] безопасен: linkId у всех гнёзд ещё -1,
     * любые перестановки не ломают связки и проверку решаемости. rnd не
     * потребляется — поток случайных чисел [setupLinks] не сдвигается. Раскладки,
     * где верхушки колонок и так достижимы, не меняются, поэтому текущие
     * прохождения уровней 1–5 и детерминизм от seed'а уровня сохраняются.
     */
    private fun promoteReachableColorsToTop() {
        // Достижимость цвета в нетронутой картине: клетка сахара этого цвета
        // касается открытого пространства (пустой клетки или края сетки), откуда
        // муравей может подойти, не разбирая посторонний сахар.
        val reachable = BooleanArray(levelPalette.size)
        for (y in 0 until Pictures.H) {
            for (x in 0 until Pictures.W) {
                val v = grid[y][x]
                if (v < 0) continue
                val exposed = (x == 0 || grid[y][x - 1] < 0) ||
                    (x == Pictures.W - 1 || grid[y][x + 1] < 0) ||
                    (y == 0 || grid[y - 1][x] < 0) ||
                    (y == Pictures.H - 1 || grid[y + 1][x] < 0)
                if (exposed) reachable[v] = true
            }
        }
        // Кандидаты-доноры: гнёзда достижимого цвета, не являющиеся вершиной
        // своей колонки (вершина достижимого цвета уже корректна).
        val pool = ArrayList<Nest>()
        for (col in columns) {
            val top = col.firstOrNull()
            for (n in col) {
                if (n !== top && reachable[n.colorIndex]) pool.add(n)
            }
        }
        for (c in 0 until COLS) {
            val col = columns[c]
            if (col.isEmpty() || reachable[col[0].colorIndex]) continue
            val ownIdx = col.indices.firstOrNull { it > 0 && reachable[col[it].colorIndex] }
            val donor = if (ownIdx != null) col[ownIdx] else pool.firstOrNull() ?: continue
            val oldTop = col[0]
            if (ownIdx != null) {
                col[ownIdx] = oldTop
                col[0] = donor
                pool.removeAll { it === donor }
            } else {
                col[0] = donor
                val dc = columns.indexOfFirst { ch -> ch.any { it === donor } }
                val dr = columns[dc].indexOfFirst { it === donor }
                columns[dc][dr] = oldTop
                pool.remove(donor)
            }
        }
    }

    /**
     * Создаёт случайные связки гнёзд (со 2-го уровня), гарантируя отсутствие дедлоков.
     * Связанные гнёзда могут быть любых цветов и лежать в разных местах буфера.
     */
    private fun setupLinks(rnd: Random) {
        if (levelNumber < 2) return
        val targetLinks = (1 + (levelNumber - 2) / 2).coerceAtMost(5)
        var nextLinkId = 0
        var attempts = 0
        while (nextLinkId < targetLinks && attempts < 60) {
            attempts++
            val free = mutableListOf<Pair<Int, Int>>()
            for (c in 0 until COLS) {
                val limit = min(columns[c].size, VISIBLE + 2)
                for (r in 0 until limit) {
                    if (columns[c][r].linkId < 0) free.add(c to r)
                }
            }
            val groupSize = if (levelNumber >= 5 && free.size >= 3 && rnd.nextFloat() < 0.35f) 3 else 2
            if (free.size < groupSize) break
            free.shuffle(rnd)
            val chosen = free.take(groupSize)
            val id = nextLinkId
            for ((c, r) in chosen) columns[c][r].linkId = id
            if (isBufferSolvable()) {
                nextLinkId++
            } else {
                for ((c, r) in chosen) columns[c][r].linkId = -1
            }
        }
    }

    /** Проверяет, можно ли полностью разобрать текущий буфер без взаимной блокировки связок. */
    private fun isBufferSolvable(): Boolean {
        val sim = List(COLS) { c -> columns[c].map { it.linkId }.toMutableList() }
        while (sim.any { it.isNotEmpty() }) {
            var progressed = false
            // 1. Одиночное гнездо в первом ряду
            for (c in 0 until COLS) {
                if (sim[c].isNotEmpty() && sim[c][0] < 0) {
                    sim[c].removeAt(0)
                    progressed = true
                    break
                }
            }
            if (progressed) continue
            // 2. Связка: вся в первом ряду (row == 0) или подряд сверху в одной колонке
            val linkPositions = HashMap<Int, MutableList<Pair<Int, Int>>>()
            for (c in 0 until COLS) {
                for (r in sim[c].indices) {
                    val id = sim[c][r]
                    if (id >= 0) linkPositions.getOrPut(id) { mutableListOf() }.add(c to r)
                }
            }
            for (id in linkPositions.keys.sorted()) {
                val pos = linkPositions.getValue(id)
                val allTopRow = pos.all { it.second == 0 }
                val sameCol = pos.all { it.first == pos[0].first }
                val contiguousFromTop = sameCol && pos.map { it.second }.sorted() == pos.indices.toList()
                if (allTopRow || contiguousFromTop) {
                    for ((c, r) in pos.sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })) {
                        sim[c].removeAt(r)
                    }
                    progressed = true
                    break
                }
            }
            if (!progressed) return false
        }
        return true
    }

    /** Можно ли сейчас поставить гнездо (или всю его связку) из буфера на панель. */
    fun canPlaceNest(columnIndex: Int, rowIndex: Int): Boolean {
        if (won || lost) return false
        val col = columns.getOrNull(columnIndex) ?: return false
        val nest = col.getOrNull(rowIndex) ?: return false
        val freeSlots = panel.count { it == null }
        if (nest.linkId < 0) {
            return rowIndex == 0 && freeSlots >= 1
        }
        val positions = findLinkPositions(nest.linkId)
        if (positions.isEmpty() || freeSlots < positions.size) return false
        val allTopRow = positions.all { it.second == 0 }
        val sameCol = positions.all { it.first == columnIndex }
        val contiguousFromTop = sameCol && positions.map { it.second }.sorted() == positions.indices.toList()
        return allTopRow || contiguousFromTop
    }

    /** Есть ли у связки гнёзда, которые ещё не видны в буфере (row >= VISIBLE). */
    fun hasHiddenLinkPartner(linkId: Int): Boolean {
        if (linkId < 0) return false
        for (c in 0 until COLS) {
            for (r in VISIBLE until columns[c].size) {
                if (columns[c][r].linkId == linkId) return true
            }
        }
        return false
    }

    /** Причина, по которой верхнее гнездо сейчас нельзя поставить, или null если можно. */
    fun blockReason(columnIndex: Int, rowIndex: Int): String? {
        val nest = columns.getOrNull(columnIndex)?.getOrNull(rowIndex) ?: return null
        val freeSlots = panel.count { it == null }
        if (nest.linkId < 0) {
            return when {
                rowIndex != 0 -> "Одиночное гнездо можно поставить только из верхнего ряда"
                freeSlots < 1 -> "На панели нет свободных ячеек"
                else -> null
            }
        }
        val positions = findLinkPositions(nest.linkId)
        val allTopRow = positions.all { it.second == 0 }
        val sameCol = positions.all { it.first == columnIndex }
        val contiguousFromTop = sameCol && positions.map { it.second }.sorted() == positions.indices.toList()
        if (!allTopRow && !contiguousFromTop) {
            return "Связка из ${positions.size} гнёзд: выведите остальные в верхний ряд"
        }
        if (freeSlots < positions.size) {
            return "Нужно ${positions.size} свободных ячеек на панели"
        }
        return null
    }

    private fun findLinkPositions(linkId: Int): List<Pair<Int, Int>> {
        val out = mutableListOf<Pair<Int, Int>>()
        for (c in 0 until COLS) {
            for (r in columns[c].indices) {
                if (columns[c][r].linkId == linkId) out.add(c to r)
            }
        }
        return out
    }

    /** Поставить гнездо (или всю его связку) из буфера на свободные ячейки панели. */
    fun placeNest(columnIndex: Int, rowIndex: Int = 0): Boolean {
        if (!canPlaceNest(columnIndex, rowIndex)) return false
        val nest = columns[columnIndex][rowIndex]
        if (nest.linkId < 0) {
            val slot = panel.indexOfFirst { it == null }
            panel[slot] = columns[columnIndex].removeAt(rowIndex)
            layoutVersion++
            Log.d(TAG, "placeNest(col=$columnIndex, row=$rowIndex) -> panel slot $slot")
            return true
        }
        val positions = findLinkPositions(nest.linkId)
            .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        val placed = positions.map { (c, r) -> columns[c][r] }
        for ((c, r) in positions.sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })) {
            columns[c].removeAt(r)
        }
        layoutVersion++
        for (n in placed) {
            val slot = panel.indexOfFirst { it == null }
            panel[slot] = n
        }
        Log.d(TAG, "placeLinkedNests(link=${nest.linkId}, count=${placed.size})")
        return true
    }

    /** Поставить верхнее гнездо колонки на первую свободную ячейку панели. */
    fun placeTopNest(columnIndex: Int): Boolean = placeNest(columnIndex, 0)

    /**
     * Можно ли сейчас поставить хотя бы одно гнездо или связку из буфера на
     * панель. Логика дословно прежняя; в [tick] закэширована по [layoutVersion],
     * инкрементируемому во всех точках изменения panel.
     */
    private fun computeAnyCanPlace(): Boolean = (0 until COLS).any { c ->
        (0 until min(columns[c].size, VISIBLE)).any { r -> canPlaceNest(c, r) }
    }

    /** Шаг симуляции; dt — секунды с прошлого кадра. */
    fun tick(dt: Double) {
        if (won || lost) return
        tickCount++

        // спавн муравьёв из гнёзд — только если есть достижимый сахар их цвета
        refreshReachable()
        val seekingByColor = IntArray(levelPalette.size)
        for (ant in ants) {
            if (!ant.carrying) seekingByColor[ant.colorIndex]++
        }
        for (i in 0 until PANEL) {
            val nest = panel[i] ?: continue
            if (nest.antsLeft > 0) {
                val c = nest.colorIndex
                if (seekingByColor[c] < reachableByColor[c]) {
                    nest.spawnAcc += dt
                    if (nest.spawnAcc >= SPAWN_INTERVAL) {
                        nest.spawnAcc -= SPAWN_INTERVAL
                        nest.antsLeft--
                        seekingByColor[c]++
                        ants.add(Ant(c, panelX(i).toFloat(), PANEL_Y.toFloat()))
                        if (nest.antsLeft == 0) { panel[i] = null; layoutVersion++ } // гнездо иссякло и исчезает
                    }
                } else {
                    // Ждём, пока откроется путь к сахару; при открытии выйдет сразу
                    nest.spawnAcc = min(nest.spawnAcc + dt, SPAWN_INTERVAL)
                }
            }
        }

        for (ant in ants) stepAnt(ant, dt)
        ants.removeAll { it.done }

        if (sugarLeft == 0 && ants.isEmpty()) {
            won = true
            return
        }
        refreshReachable()
        val anyWorking = ants.any { !it.stuck }
        val anyNestCanSpawn = panel.any { nest ->
            nest != null && nest.antsLeft > 0 && reachableByColor[nest.colorIndex] > 0
        }
        if (cachedAnyCanPlaceVersion != layoutVersion) {
            cachedAnyCanPlace = computeAnyCanPlace()
            cachedAnyCanPlaceVersion = layoutVersion
        }
        val anyCanPlace = cachedAnyCanPlace
        val everythingSpent = panel.all { it == null } && columns.all { it.isEmpty() }
        if (sugarLeft > 0 &&
            ((!anyCanPlace && !anyWorking && !anyNestCanSpawn) || (everythingSpent && ants.isEmpty()))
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
            onPitDrop()
        }
    }

    private fun plan(ant: Ant) {
        if (ant.carrying) {
            ant.path = bfs(ant.cell, pitTargets) ?: run {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
        } else {
            val targets = sugarTargetsOf(ant.colorIndex)
            if (targets.isEmpty()) {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
            ant.path = bfs(ant.cell, targets, preferBottomLeft = true) ?: run {
                ant.stuck = true
                ant.stuckVersion = gridVersion
                return
            }
        }
        ant.stuck = false
        ant.stuckVersion = -1
    }

    // Буферы BFS для refreshReachable(), переиспользуются между прогонами:
    // убираем аллокацию BooleanArray/IntArray (~W*(PANEL_Y+1) элементов) при
    // каждом gridVersion++; заполняются перед каждым прогоном, семантика та же.
    private var reachVisited = BooleanArray(W * (PANEL_Y + 1))
    private var reachQueue = IntArray(W * (PANEL_Y + 1))

    /**
     * Подсчёт достижимых из коридора сахарных пикселей каждого цвета.
     * Пересчитывается только при изменении сетки (gridVersion).
     */
    private fun refreshReachable() {
        if (reachableVersion == gridVersion) return
        reachableVersion = gridVersion
        reachableByColor.fill(0)
        val total = W * (PANEL_Y + 1)
        if (reachVisited.size != total) {
            reachVisited = BooleanArray(total)
            reachQueue = IntArray(total)
        }
        val visited = reachVisited.apply { fill(false) }
        val q = reachQueue
        var head = 0
        var tail = 0
        val startIdx = PANEL_Y * W
        visited[startIdx] = true
        q[tail++] = startIdx

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = q[head++]
            val cx = cur % W
            val cy = cur / W
            for (i in 0..3) {
                val nx = cx + dx[i]
                val ny = cy + dy[i]
                if (nx < 0 || nx >= W || ny < 0 || ny > PANEL_Y) continue
                val nIdx = ny * W + nx
                if (visited[nIdx]) continue
                visited[nIdx] = true
                if (ny in 1..H) {
                    val color = grid[ny - 1][nx]
                    if (color >= 0) {
                        reachableByColor[color]++
                        continue
                    }
                }
                if (walkable(nx, ny)) {
                    q[tail++] = nIdx
                }
            }
        }
    }

    /**
     * Сахарные клетки каждого цвета с кэшем по gridVersion: сетка
     * пересканируется один раз на изменение сетки (убор сахара), а не при
     * каждом plan() каждого муравья. Содержимое множеств идентично прежнему
     * sugarCellsOf — выбор цели и детерминизм симуляции не меняются.
     */
    private fun sugarTargetsOf(colorIndex: Int): Set<P> {
        if (sugarTargetsVersion != gridVersion) {
            sugarTargetsVersion = gridVersion
            val byColor = Array(levelPalette.size) { mutableListOf<P>() }
            for (y in 0 until H) for (x in 0 until W) {
                val c = grid[y][x]
                if (c in byColor.indices) byColor[c].add(P(x, y + 1))
            }
            for (i in sugarTargetsByColor.indices) sugarTargetsByColor[i] = byColor[i].toSet()
        }
        return sugarTargetsByColor[colorIndex]
    }

    /**
     * BFS: кратчайший путь от start к цели.
     * Если preferBottomLeft = true — среди всех достижимых целей выбирается
     * самая нижняя (max y), а при равенстве — самая левая (min x).
     */
    private fun bfs(start: P, targets: Set<P>, preferBottomLeft: Boolean = false): List<P>? {
        if (start in targets) return emptyList()
        val total = W * (PANEL_Y + 1)
        val startIdx = start.y * W + start.x
        val isTarget = BooleanArray(total)
        for (t in targets) isTarget[t.y * W + t.x] = true

        val prev = IntArray(total) { -1 }
        val visited = BooleanArray(total)
        visited[startIdx] = true
        val q = IntArray(total)
        var head = 0
        var tail = 0
        q[tail++] = startIdx

        var bestIdx = -1
        var bestX = Int.MAX_VALUE
        var bestY = Int.MIN_VALUE

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = q[head++]
            val cx = cur % W
            val cy = cur / W
            for (i in 0..3) {
                val nx = cx + dx[i]
                val ny = cy + dy[i]
                if (nx < 0 || nx >= W || ny < 0 || ny > PANEL_Y) continue
                val nIdx = ny * W + nx
                if (visited[nIdx]) continue
                val targetHit = isTarget[nIdx]
                if (!targetHit && !walkable(nx, ny)) continue
                visited[nIdx] = true
                prev[nIdx] = cur
                if (targetHit) {
                    if (!preferBottomLeft) {
                        bestIdx = nIdx
                        head = tail
                        break
                    }
                    if (ny > bestY || (ny == bestY && nx < bestX)) {
                        bestIdx = nIdx
                        bestX = nx
                        bestY = ny
                    }
                    continue
                }
                q[tail++] = nIdx
            }
        }
        if (bestIdx < 0) return null
        val path = ArrayList<P>()
        var c = bestIdx
        while (c != startIdx) {
            path.add(P(c % W, c / W))
            c = prev[c]
        }
        path.reverse()
        return path
    }

    private fun walkable(x: Int, y: Int): Boolean = when {
        y == 0 -> x in PIT_X0..PIT_X1        // ряд ямы
        y <= H -> grid[y - 1][x] == -1       // картина: пустые клетки
        else -> true                          // коридор и ряд панели
    }

    companion object {
        const val TAG = "SweetColony"
        const val W = Pictures.W
        const val H = Pictures.H
        const val PIT_W = 32
        const val PIT_X0 = (W - PIT_W) / 2
        const val PIT_X1 = PIT_X0 + PIT_W - 1
        const val CORRIDOR_Y = H + 1
        const val PANEL_Y = CORRIDOR_Y
        const val PANEL = 6
        const val COLS = 4
        const val VISIBLE = 4
        const val MAX_NEST_ANTS = 99
        const val SPEED = 24.0          // клеток в секунду
        const val SPAWN_INTERVAL = 0.35 // секунд между выходами муравьёв из гнезда

        fun panelX(i: Int) = ((i + 0.5) * W / PANEL).toInt().coerceIn(0, W - 1)
        fun pitXs(): IntRange = PIT_X0..PIT_X1
    }
}
