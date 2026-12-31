package com.phamthang.base.levelgen

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.belt.BeltShape
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.geometry.Box
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.level.Fence
import com.phamthang.base.domain.game.level.Level
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Thông số của một độ khó. Các khoảng đi từ màn đầu tới màn cuối của độ khó: màn sau nhiều xe, nhiều chướng ngại hơn
 * và tỉ lệ thắng giảm dần từ đầu trên xuống đầu dưới của [target].
 * [belt] hình [shape] chứa ngần ấy hàng khách; băng càng ngắn thì bến càng dễ kẹt.
 * [mix] là tỉ lệ xe 4, 6 và 10 chỗ, chưa tính [trucks] xe Truck.
 * [group] là số cặp khách cùng màu đứng liền nhau: càng nhỏ thì khách càng xen màu.
 * [mixed] là số xe có khách đứng xen nhau. [target] là tỉ lệ thắng mong muốn của [LevelBot.CARELESS],
 * [minFair] là tỉ lệ thắng thấp nhất của người chơi máy giỏi hơn khi không mở thêm ô bến.
 */
data class Difficulty(
    val number: Int,
    val shape: BeltShape,
    val belt: Int,
    val buses: IntRange,
    val colors: Int,
    val docks: Int,
    val lives: Int,
    val group: IntRange,
    val mixed: Int,
    val target: ClosedFloatingPointRange<Float>,
    val trucks: Int = 0,
    val mix: List<Int> = listOf(4, 4, 2),
    val diagonal: Float = 0f,
    val keyFences: IntRange = NONE,
    val countdownFences: IntRange = NONE,
    val hidden: IntRange = NONE,
    val frozen: IntRange = NONE,
    val spinners: IntRange = NONE,
    val pairs: IntRange = NONE,
    val minFair: Float = 0.3f
) {
    companion object {
        private val NONE = 0..0

        val all = listOf(
            Difficulty(1, BeltShape.CIRCLE, 18, 8..8, 3, 4, 3, 2..5, 3, 0.95f..1f, mix = listOf(2, 3, 3), minFair = 0.95f),
            Difficulty(
                2, BeltShape.OVAL, 20, 10..10, 3, 4, 3, 2..4, 4, 0.90f..1f, mix = listOf(3, 3, 4), diagonal = 0.2f,
                hidden = 1..1, minFair = 0.9f
            ),
            Difficulty(
                3, BeltShape.SQUARE, 22, 12..12, 4, 4, 3, 2..4, 4, 0.85f..1f, trucks = 1, diagonal = 0.1f,
                keyFences = 1..1, minFair = 0.8f
            ),
            Difficulty(
                4, BeltShape.PILL, 24, 14..14, 4, 4, 3, 1..3, 5, 0.75f..0.95f, trucks = 1, diagonal = 0.1f,
                keyFences = 1..1, hidden = 1..1, spinners = 2..2, minFair = 0.6f
            ),
            Difficulty(
                5, BeltShape.HEXAGON, 22, 16..16, 4, 3, 3, 1..3, 5, 0.60f..0.85f, trucks = 1, diagonal = 0.1f,
                keyFences = 1..1, hidden = 2..2, spinners = 2..2, minFair = 0.5f
            ),
            Difficulty(
                6, BeltShape.OVAL, 18, 18..18, 6, 3, 2, 1..2, 9, 0.50f..0.80f, trucks = 1, diagonal = 0.1f,
                keyFences = 1..1, hidden = 2..2, spinners = 1..1, pairs = 2..2, minFair = 0.4f
            ),
            Difficulty(
                7, BeltShape.TRIANGLE, 20, 19..19, 6, 3, 2, 1..2, 9, 0.35f..0.60f, trucks = 1, diagonal = 0.1f,
                keyFences = 1..1, countdownFences = 1..1, hidden = 2..2, spinners = 1..1, pairs = 1..1
            ),
            Difficulty(
                8, BeltShape.SQUARE, 18, 21..21, 6, 2, 2, 1..2, 7, 0.20f..0.45f, trucks = 1,
                keyFences = 1..1, countdownFences = 1..1, hidden = 2..2, frozen = 2..2, spinners = 2..2, pairs = 1..1
            ),
            Difficulty(
                9, BeltShape.PILL, 18, 22..22, 6, 2, 2, 1..2, 8, 0.10f..0.30f, trucks = 2,
                keyFences = 1..1, countdownFences = 1..1, hidden = 3..3, frozen = 2..2, spinners = 2..2
            ),
            Difficulty(
                10, BeltShape.CIRCLE, 16, 24..24, 6, 2, 1, 1..2, 8, 0f..0.15f, trucks = 2,
                keyFences = 1..1, countdownFences = 1..1, hidden = 3..3, frozen = 3..3, spinners = 3..3
            )
        )
    }
}

/** Giá trị trong khoảng tại [progress] từ 0 tới 1. */
fun IntRange.at(progress: Float) = first + ((last - first) * progress + 0.5f).toInt()

/** Hình dáng chung của đám xe trong bãi. Giá trị càng nhỏ thì càng gần giữa; [x], [z] tính từ giữa bãi. */
enum class LotShape(val distance: (x: Float, z: Float) -> Float) {
    // Bãi cao hơn rộng nên khoảng cách theo chiều dọc được tính nhẹ hơn
    ROUND({ x, z -> x * x + z * z / 1.6f }),
    TALL({ x, z -> x * x * 1.8f + z * z / 2f }),
    SQUARE({ x, z -> max(abs(x), abs(z) / 1.25f).pow(2) * 1.3f }),
    WIDE({ x, z -> x * x / 1.5f + z * z * 1.1f }),
    DIAMOND({ x, z -> (abs(x) + abs(z) / 1.25f).pow(2) * 0.7f })
}

/** Hướng của đa số xe: [vertical] là phần xe nằm dọc. */
enum class LotFlow(val vertical: Float) { MIXED(0.5f), ROWS(0.2f), COLUMNS(0.8f) }

/**
 * Sinh màn chơi. Cùng một [seed] luôn cho cùng một màn.
 * [progress] từ 0 (màn đầu của độ khó) tới 1 (màn cuối).
 */
class LevelGenerator(
    private val difficulty: Difficulty,
    private val progress: Float,
    private val shape: LotShape,
    private val flow: LotFlow,
    seed: Int
) {
    private val random = Random(seed)
    private val palette = BusColor.entries.shuffled(random).take(difficulty.colors)
    private val keyFences = difficulty.keyFences.at(progress)
    private val countdownFences = difficulty.countdownFences.at(progress)
    private val hiddenCount = difficulty.hidden.at(progress)
    private val frozenCount = difficulty.frozen.at(progress)
    private val spinnerCount = difficulty.spinners.at(progress)
    private val pairCount = difficulty.pairs.at(progress)

    /** Trả về null khi lần thử này không ra màn hợp lệ. Độ khó do nơi gọi đo bằng [LevelBot]. */
    fun create(): Level? {
        val count = difficulty.buses.at(progress)
        val parked = List(LAYOUTS) { layOut(count) }.filterNotNull().filterNot(::isStrip).minByOrNull(::spread) ?: return null
        val directed = findDirections(parked) ?: return null
        val colored = colorBuses(directed)
        val level = addObstacles(colored) ?: return null
        val order = departureOrder(level) ?: return null
        return addPassengers(level, order)
    }

    /** Xếp xe sát nhau từ giữa bãi ra ngoài. */
    private fun layOut(count: Int): List<BusSpec>? {
        val placed = ArrayList<BusSpec>()
        // Truck to nhất nên được đặt trước, ở giữa bãi
        for (size in List(difficulty.trucks) { BusSize.TRUCK } + smallSizes(count - difficulty.trucks)) {
            var best: BusSpec? = null
            var bestScore = Float.MAX_VALUE
            repeat(TRIES) {
                val angle = if (size == BusSize.TRUCK) random.nextInt(2) * 180f else randomAngle()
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

    /** Xe 4, 6 và 10 chỗ chia theo tỉ lệ của độ khó, thứ tự ngẫu nhiên. */
    private fun smallSizes(count: Int): List<BusSize> {
        val (mini, small) = difficulty.mix
        return List(count) { i ->
            val share = i * difficulty.mix.sum() / count.toFloat()
            if (share < mini) BusSize.MINI else if (share < mini + small) BusSize.SMALL else BusSize.BIG
        }.shuffled(random)
    }

    private fun randomAngle(): Float {
        val axis = if (random.nextFloat() < flow.vertical) 0f else 90f
        val tilt = if (random.nextFloat() < difficulty.diagonal) 45f else 0f
        return axis + tilt + random.nextInt(2) * 180f
    }

    /** Độ loãng của bãi; một xe nằm lẻ loi ở xa bị tính nặng. */
    private fun spread(buses: List<BusSpec>) = buses.map { fromCenter(it.x, it.z) }.let { it.sum() + it.max() * 4f }

    /** Đám xe thành một dải hẹp, để trống hai bên bãi. */
    private fun isStrip(buses: List<BusSpec>): Boolean {
        val boxes = buses.map(::box)
        val width = boxes.maxOf { it.x + halfX(it) } - boxes.minOf { it.x - halfX(it) }
        val height = boxes.maxOf { it.z + halfZ(it) } - boxes.minOf { it.z - halfZ(it) }
        return max(width, height) > min(width, height) * MAX_ASPECT
    }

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
        val colors = List(buses.size) { palette[it % palette.size] }.shuffled(random)
        return buses.mapIndexed { i, bus -> bus.copy(color = colors[i]) }
    }

    private fun addObstacles(buses: List<BusSpec>): Level? {
        val fences = ArrayList<Fence>()
        repeat(keyFences + countdownFences) { i ->
            val openAfter = if (i < keyFences) 0 else random.nextInt(buses.size / 4, buses.size / 2 + 1)
            fences += placeFence(buses, fences, openAfter) ?: return null
        }
        // Truck không mang chướng ngại nào
        val normal = buses.indices.filter { buses[it].size != BusSize.TRUCK }
        val free = normal.filter { !hits(buses[it], fences.map(::box)) }.shuffled(random).toMutableList()
        val key = if (keyFences > 0) free.removeFirstOrNull() ?: return null else -1
        val blockedAtStart = GameEngine(level(buses, fences)).let { engine -> engine.buses.map(engine::isBlocked) }
        // Xe có đường trống ngay từ đầu thì giấu màu cũng vô ích
        val hidden = normal.filter { it != key && blockedAtStart[it] }.shuffled(random).take(hiddenCount)
        val frozen = (normal - key - hidden.toSet()).shuffled(random).take(frozenCount)
        if (hidden.size < hiddenCount || frozen.size < frozenCount) return null
        val plain = normal - key - hidden.toSet() - frozen.toSet()
        val pairs = if (pairCount > 0) pickPairs(buses, fences, plain) else emptyList()
        val spinners = if (spinnerCount > 0) pickSpinners(buses, fences, plain - pairs.flatten().toSet()) else emptyList()
        if (pairs.size < pairCount || spinners.size < spinnerCount) return null
        val marked = buses.mapIndexed { i, bus ->
            bus.copy(
                isHidden = i in hidden,
                frozenFor = if (i in frozen) random.nextInt(2, buses.size / 3 + 1) else 0,
                hasKey = i == key,
                isSpinner = i in spinners,
                link = pairs.indexOfFirst { i in it } + 1
            )
        }
        return level(marked, fences)
    }

    /** Các cặp xe nằm gần nhau, không cản đường nhau và dây xích không vắt qua xe khác hay rào. */
    private fun pickPairs(buses: List<BusSpec>, fences: List<Fence>, from: List<Int>): List<List<Int>> {
        val result = ArrayList<List<Int>>()
        val candidates = from.flatMap { a -> from.filter { it > a }.map { listOf(a, it) } }.shuffled(random)
        for (pair in candidates) {
            if (result.size == pairCount) break
            val (a, b) = pair.map { buses[it] }
            val others = buses.indices.filter { it !in pair }.map { box(buses[it]) } + fences.map(::box)
            if (result.none { it.any(pair::contains) } && !hits(a, listOf(box(b))) && !hits(b, listOf(box(a))) && isChainClear(a, b, others)) {
                result += pair
            }
        }
        return result
    }

    private fun isChainClear(a: BusSpec, b: BusSpec, others: List<Box>): Boolean {
        fun tailX(bus: BusSpec) = bus.x - sin(bus.angle * Layout.DEG) * (bus.size.length / 2 - HOOK_FROM_TAIL)
        fun tailZ(bus: BusSpec) = bus.z + cos(bus.angle * Layout.DEG) * (bus.size.length / 2 - HOOK_FROM_TAIL)
        val dx = tailX(b) - tailX(a)
        val dz = tailZ(b) - tailZ(a)
        if (hypot(dx, dz) !in CHAIN_LENGTH) return false
        return (0..CHAIN_STEPS).none { step ->
            val t = step / CHAIN_STEPS.toFloat()
            others.any { it.contains(tailX(a) + dx * t, tailZ(a) + dz * t, CHAIN_MARGIN) }
        }
    }

    /** Xe chỉ có đúng một đầu đang trống được chọn trước, vì khi đó lúc nào quay đầu mới đáng tính. */
    private fun pickSpinners(buses: List<BusSpec>, fences: List<Fence>, from: List<Int>): List<Int> =
        from.shuffled(random).sortedBy { index ->
            val others = buses.indices.filter { it != index }.map { box(buses[it]) } + fences.map(::box)
            if (hits(buses[index], others) != hits(turned(buses[index]), others)) 0 else 1
        }.take(spinnerCount)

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

    /** Xe đổi hướng có thể quay vào thế kẹt, nên thử vài thứ tự trước khi bỏ màn. */
    private fun departureOrder(level: Level): List<Int>? {
        val tries = if (level.buses.any { it.isSpinner }) ORDER_TRIES else 1
        return (1..tries).firstNotNullOfOrNull { randomOrder(level) }
    }

    /** Một thứ tự đưa hết xe ra bến theo đúng luật của [GameEngine], hoặc null nếu bị kẹt giữa chừng. */
    private fun randomOrder(level: Level): List<Int>? {
        val left = level.buses.indices.toMutableList()
        val order = ArrayList<Int>()
        var taps = 0
        while (left.isNotEmpty()) {
            val buses = level.buses.map { if (it.isSpinner && taps % 2 == 1) turned(it) else it }
            fun groupOf(index: Int) = left.filter { it == index || (buses[it].link != 0 && buses[it].link == buses[index].link) }
            val closed = level.fences.filter { fence ->
                if (fence.openAfter == 0) left.any { level.buses[it].hasKey } else order.size < fence.openAfter
            }.map(::box)
            val next = left.shuffled(random).firstOrNull { index ->
                buses[index].frozenFor <= order.size && groupOf(index).none { one ->
                    hits(buses[one], closed + left.filter { it != one }.map { box(buses[it]) })
                }
            } ?: return null
            val group = groupOf(next)
            left -= group.toSet()
            order += group
            taps++
        }
        return order
    }

    /** Xếp khách theo thứ tự xe ra, vài xe liền nhau thì khách đứng xen màu. */
    private fun addPassengers(level: Level, order: List<Int>): Level {
        val pairs = ArrayList<BusColor>()
        val coming = ArrayDeque(order.map { level.buses[it] })
        val open = ArrayList<Pair<BusColor, Int>>()
        while (coming.isNotEmpty() || open.isNotEmpty()) {
            while (open.size < difficulty.mixed && coming.isNotEmpty()) {
                coming.removeFirst().let { open += it.color to it.size.seats / Layout.PAIR_SIZE }
            }
            val index = random.nextInt(open.size)
            val (color, left) = open[index]
            val count = min(left, difficulty.group.random(random))
            repeat(count) { pairs += color }
            if (count == left) open.removeAt(index) else open[index] = color to left - count
        }
        val onBelt = difficulty.belt * Layout.PAIRS_PER_ROW
        // Chia theo hàng chứ không theo cặp, để hai đường chờ đều đủ cả hai làn
        val (left, right) = pairs.drop(onBelt).withIndex().partition { it.index / Layout.PAIRS_PER_ROW % 2 == 0 }
        return level.copy(ring = pairs.take(onBelt), leftQueue = left.map { it.value }, rightQueue = right.map { it.value })
    }

    private fun level(buses: List<BusSpec>, fences: List<Fence>) = Level(
        buses, emptyList(), emptyList(), emptyList(), fences, difficulty.docks, difficulty.lives, difficulty.number,
        difficulty.shape, difficulty.belt
    )

    private fun hits(bus: BusSpec, obstacles: List<Box>): Boolean {
        val shape = Bus(0, bus)
        return (1..LOT_STEPS).any { step -> shape.parkedBox(step * STEP).let { box -> obstacles.any { it.overlaps(box) } } }
    }

    private fun box(bus: BusSpec, margin: Float = 0f) = Bus(0, bus).parkedBox(margin = margin)

    private fun box(fence: Fence, margin: Float = 0f) =
        Box(fence.x, fence.z, fence.angle, Layout.FENCE_WIDTH / 2 + margin, Layout.FENCE_LENGTH / 2 + margin)

    private fun isInLot(box: Box) = abs(box.x) + halfX(box) <= LOT_X &&
        box.z - halfZ(box) >= LOT_TOP && box.z + halfZ(box) <= LOT_BOTTOM

    /** Nửa bề ngang và nửa chiều cao của khung bao quanh [box]. */
    private fun halfX(box: Box) = extent(box.angle, box.halfLength, box.halfWidth)

    private fun halfZ(box: Box) = extent(box.angle, box.halfWidth, box.halfLength)

    private fun extent(angle: Float, alongSin: Float, alongCos: Float) =
        abs(sin(angle * Layout.DEG)) * alongSin + abs(cos(angle * Layout.DEG)) * alongCos

    private fun fromCenter(x: Float, z: Float) = shape.distance(x, z - LOT_CENTER)

    private companion object {
        const val LAYOUTS = 6
        const val MAX_ASPECT = 1.5f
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
        const val ORDER_TRIES = 8
        const val HOOK_FROM_TAIL = 0.75f
        const val CHAIN_STEPS = 12
        const val CHAIN_MARGIN = 0.4f
        val CHAIN_LENGTH = 1.5f..8f
    }
}
