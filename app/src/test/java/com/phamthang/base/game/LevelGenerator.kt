package com.phamthang.base.game

import com.phamthang.base.domain.game.Box
import com.phamthang.base.domain.game.Bus
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.Fence
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Thông số của một độ khó. Trong cùng độ khó, màn sau có nhiều xe hơn màn trước.
 * [group] là số hàng khách cùng màu đứng liền nhau: càng nhỏ thì khách càng xen màu.
 * [mixed] là số xe có khách đứng xen nhau. [target] là tỉ lệ thắng mong muốn của [LevelBot.CARELESS].
 */
data class Difficulty(
    val number: Int,
    val buses: IntRange,
    val colors: Int,
    val docks: Int,
    val lives: Int,
    val group: IntRange,
    val mixed: Int,
    val target: ClosedFloatingPointRange<Float>,
    val diagonal: Float = 0f,
    val keyFences: Int = 0,
    val countdownFences: Int = 0,
    val hidden: Int = 0,
    val frozen: Int = 0
) {
    companion object {
        val all = listOf(
            Difficulty(1, 5..8, 3, 4, 3, 4..8, 2, 0.95f..1f),
            Difficulty(2, 7..10, 3, 4, 3, 3..7, 3, 0.90f..1f, diagonal = 0.2f),
            Difficulty(3, 9..12, 4, 4, 3, 3..6, 3, 0.80f..1f, diagonal = 0.1f, keyFences = 1),
            Difficulty(4, 11..14, 4, 4, 3, 1..3, 6, 0.75f..1f, diagonal = 0.1f, keyFences = 2),
            Difficulty(5, 12..14, 4, 3, 3, 1..3, 5, 0.60f..0.90f, diagonal = 0.1f, keyFences = 2),
            Difficulty(6, 13..16, 5, 3, 2, 1..4, 6, 0.50f..0.75f, diagonal = 0.1f, keyFences = 1, hidden = 3),
            Difficulty(7, 14..17, 5, 3, 2, 1..3, 6, 0.35f..0.60f, diagonal = 0.1f, keyFences = 1, countdownFences = 1, hidden = 3),
            Difficulty(8, 16..18, 5, 3, 2, 1..3, 7, 0.20f..0.45f, keyFences = 1, countdownFences = 1, hidden = 3, frozen = 2),
            Difficulty(9, 15..18, 6, 2, 2, 2..5, 3, 0.05f..0.30f, keyFences = 1, countdownFences = 1, hidden = 4, frozen = 2),
            Difficulty(10, 18..20, 6, 2, 1, 1..4, 3, 0f..0.10f, keyFences = 1, countdownFences = 2, hidden = 5, frozen = 3)
        )
    }
}

/** Sinh màn chơi. Cùng một [seed] luôn cho cùng một màn. */
class LevelGenerator(private val difficulty: Difficulty, private val progress: Float, seed: Int) {
    private val random = Random(seed)

    /** Trả về null khi lần thử này không ra màn hợp lệ. Độ khó do nơi gọi đo bằng [LevelBot]. */
    fun create(): Level? {
        val count = difficulty.buses.first + ((difficulty.buses.last - difficulty.buses.first) * progress + 0.5f).toInt()
        val parked = List(LAYOUTS) { layOut(count) }.filterNotNull().minByOrNull(::spread) ?: return null
        val directed = findDirections(parked) ?: return null
        val colored = colorBuses(directed)
        val level = addObstacles(colored) ?: return null
        val order = departureOrder(level) ?: return null
        return addPassengers(level, order)
    }

    /** Xếp xe sát nhau từ giữa bãi ra ngoài. */
    private fun layOut(count: Int): List<BusSpec>? {
        val placed = ArrayList<BusSpec>()
        val sizes = List(count) { if (it < count * 2 / 5) BusSize.BIG else BusSize.SMALL }.shuffled(random)
        for (size in sizes) {
            var best: BusSpec? = null
            var bestScore = Float.MAX_VALUE
            repeat(TRIES) {
                val angle = random.nextInt(4) * 90f + if (random.nextFloat() < difficulty.diagonal) 45f else 0f
                val bus = BusSpec(BusColor.YELLOW, size, angle, random.nextInt(-27, 28) / 2f, random.nextInt(-4, 67) / 2f)
                val score = fromCenter(bus.x, bus.z) + random.nextFloat() * 4f
                if (score < bestScore && isInLot(box(bus)) && placed.none { box(it, GAP).overlaps(box(bus, GAP)) }) {
                    best = bus
                    bestScore = score
                }
            }
            placed += best ?: return null
        }
        return placed
    }

    private fun spread(buses: List<BusSpec>) = buses.sumOf { fromCenter(it.x, it.z).toDouble() }

    /** Quay đầu xe cho tới khi có thứ tự đưa hết xe ra mà không đâm. */
    private fun findDirections(buses: List<BusSpec>): List<BusSpec>? {
        val result = buses.toMutableList()
        val left = buses.indices.toMutableList()
        while (left.isNotEmpty()) {
            fun isClear(index: Int, bus: BusSpec) = !hits(bus, left.filter { it != index }.map { box(result[it]) })
            val shuffled = left.shuffled(random)
            var next = shuffled.firstOrNull { isClear(it, result[it]) }
            if (next == null) {
                next = shuffled.firstOrNull { isClear(it, turned(result[it])) } ?: return null
                result[next] = turned(result[next])
            }
            left -= next
        }
        return result
    }

    private fun turned(bus: BusSpec) = bus.copy(angle = (bus.angle + 180f) % 360f)

    private fun colorBuses(buses: List<BusSpec>): List<BusSpec> {
        val colors = List(buses.size) { BusColor.entries[it % difficulty.colors] }.shuffled(random)
        return buses.mapIndexed { i, bus -> bus.copy(color = colors[i]) }
    }

    private fun addObstacles(buses: List<BusSpec>): Level? {
        val fences = ArrayList<Fence>()
        repeat(difficulty.keyFences + difficulty.countdownFences) { i ->
            val openAfter = if (i < difficulty.keyFences) 0 else random.nextInt(buses.size / 4, buses.size / 2 + 1)
            fences += placeFence(buses, fences, openAfter) ?: return null
        }
        val free = buses.indices.filter { !hits(buses[it], fences.map(::box)) }.shuffled(random).toMutableList()
        val key = if (difficulty.keyFences > 0) free.removeFirstOrNull() ?: return null else -1
        val blockedAtStart = GameEngine(level(buses, fences)).let { engine -> engine.buses.map(engine::isBlocked) }
        // Xe có đường trống ngay từ đầu thì giấu màu cũng vô ích
        val hidden = buses.indices.filter { it != key && blockedAtStart[it] }.shuffled(random).take(difficulty.hidden)
        val frozen = (buses.indices - key - hidden.toSet()).shuffled(random).take(difficulty.frozen)
        if (hidden.size < difficulty.hidden || frozen.size < difficulty.frozen) return null
        val marked = buses.mapIndexed { i, bus ->
            bus.copy(
                isHidden = i in hidden,
                frozenFor = if (i in frozen) random.nextInt(2, buses.size / 3 + 1) else 0,
                hasKey = i == key
            )
        }
        return level(marked, fences)
    }

    /** Đặt rào ngang trước đầu một xe, ở chỗ trống gần giữa bãi nhất. */
    private fun placeFence(buses: List<BusSpec>, others: List<Fence>, openAfter: Int): Fence? {
        var best: Fence? = null
        var bestScore = Float.MAX_VALUE
        for (bus in buses) {
            if (bus.angle % 90f != 0f) continue
            for (step in 1..FENCE_STEPS) for (shift in -3..3) {
                val ahead = bus.size.length / 2 + 0.35f + step * 0.5f
                val side = shift * 0.5f
                val fx = sin(bus.angle * Layout.DEG)
                val fz = -cos(bus.angle * Layout.DEG)
                val fence = Fence((bus.angle + 90f) % 180f, bus.x + fx * ahead - fz * side, bus.z + fz * ahead + fx * side, openAfter)
                val score = fromCenter(fence.x, fence.z) + abs(side) * 6f + random.nextFloat() * 60f
                val room = box(fence, GAP)
                if (score < bestScore && isInLot(box(fence)) && buses.none { box(it).overlaps(room) } &&
                    others.none { abs(it.x - fence.x) + abs(it.z - fence.z) < FENCE_DISTANCE }
                ) {
                    best = fence
                    bestScore = score
                }
            }
        }
        return best
    }

    /** Một thứ tự đưa hết xe ra bến theo đúng luật của [GameEngine], hoặc null nếu không có. */
    private fun departureOrder(level: Level): List<Int>? {
        val left = level.buses.indices.toMutableList()
        val order = ArrayList<Int>()
        while (left.isNotEmpty()) {
            val closed = level.fences.filter { fence ->
                if (fence.openAfter == 0) left.any { level.buses[it].hasKey } else order.size < fence.openAfter
            }.map(::box)
            val next = left.shuffled(random).firstOrNull { index ->
                level.buses[index].frozenFor <= order.size &&
                    !hits(level.buses[index], closed + left.filter { it != index }.map { box(level.buses[it]) })
            } ?: return null
            left -= next
            order += next
        }
        return order
    }

    /** Xếp khách theo thứ tự xe ra, vài xe liền nhau thì khách đứng xen màu. */
    private fun addPassengers(level: Level, order: List<Int>): Level {
        val rows = ArrayList<BusColor>()
        val coming = ArrayDeque(order.map { level.buses[it] })
        val open = ArrayList<Pair<BusColor, Int>>()
        while (coming.isNotEmpty() || open.isNotEmpty()) {
            while (open.size < difficulty.mixed && coming.isNotEmpty()) {
                coming.removeFirst().let { open += it.color to it.size.seats / Layout.ROW_SIZE }
            }
            val index = random.nextInt(open.size)
            val (color, left) = open[index]
            val count = min(left, difficulty.group.random(random))
            repeat(count) { rows += color }
            if (count == left) open.removeAt(index) else open[index] = color to left - count
        }
        val queues = rows.drop(Layout.RING_SLOTS).withIndex().partition { it.index % 2 == 0 }
        return level.copy(
            ring = rows.take(Layout.RING_SLOTS),
            leftQueue = queues.first.map { it.value },
            rightQueue = queues.second.map { it.value }
        )
    }

    private fun level(buses: List<BusSpec>, fences: List<Fence>) = Level(
        buses, emptyList(), emptyList(), emptyList(), fences, difficulty.docks, difficulty.lives, difficulty.number
    )

    private fun hits(bus: BusSpec, obstacles: List<Box>): Boolean {
        val shape = Bus(0, bus)
        return (1..LOT_STEPS).any { step -> shape.parkedBox(step * STEP).let { box -> obstacles.any { it.overlaps(box) } } }
    }

    private fun box(bus: BusSpec, margin: Float = 0f) = Bus(0, bus).parkedBox(margin = margin)

    private fun box(fence: Fence, margin: Float = 0f) =
        Box(fence.x, fence.z, fence.angle, Layout.FENCE_WIDTH / 2 + margin, Layout.FENCE_LENGTH / 2 + margin)

    private fun isInLot(box: Box): Boolean {
        val sin = abs(sin(box.angle * Layout.DEG))
        val cos = abs(cos(box.angle * Layout.DEG))
        val halfX = sin * box.halfLength + cos * box.halfWidth
        val halfZ = cos * box.halfLength + sin * box.halfWidth
        return abs(box.x) + halfX <= LOT_X && box.z - halfZ >= LOT_TOP && box.z + halfZ <= LOT_BOTTOM
    }

    /** Bãi cao hơn rộng nên khoảng cách theo chiều dọc được tính nhẹ hơn. */
    private fun fromCenter(x: Float, z: Float) = x * x + (z - LOT_CENTER) * (z - LOT_CENTER) / 1.6f

    private companion object {
        const val LAYOUTS = 6
        const val TRIES = 1200
        const val GAP = 0.25f
        const val FENCE_STEPS = 6
        const val FENCE_DISTANCE = 7f
        const val LOT_X = 15.2f
        const val LOT_TOP = -3f
        const val LOT_BOTTOM = 33.4f
        const val LOT_CENTER = 15.2f
        const val STEP = 0.25f
        const val LOT_STEPS = 200
    }
}
