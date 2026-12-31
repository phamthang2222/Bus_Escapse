package com.phamthang.base.domain.game.belt

import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Path
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.dist
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Hình băng chuyền. [corners] là các đỉnh của lõi, x sang phải và y lên trên; băng chạy quanh lõi với góc bo tròn.
 * Mọi hình đều đối xứng trái phải để cửa lên xe luôn nằm giữa đáy.
 */
enum class BeltShape(internal val corners: List<Pair<Float, Float>>) {
    CIRCLE(listOf(0f to 0f)),
    OVAL(emptyList()),
    SQUARE(listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)),
    PILL(listOf(-1f to 0f, 1f to 0f)),
    HEXAGON(List(6) { cos(it * PI / 3).toFloat() to sin(it * PI / 3).toFloat() }),
    TRIANGLE(listOf(-1f to -0.62f, 1f to -0.62f, 0f to 0.95f))
}

/**
 * Băng chuyền khép kín gồm [rows] hàng, mỗi hàng 4 người chia hai cặp: làn 0 phía trong, làn 1 phía ngoài.
 * Vị trí trên băng tính bằng số hàng kể từ cửa ở giữa đáy, tăng dần ngược chiều kim đồng hồ.
 * Hai đường chờ (0 trái, 1 phải) nối vào nửa trên của băng.
 */
class Belt(val shape: BeltShape, val rows: Int) {
    // Tim băng và pháp tuyến hướng ra ngoài, lấy mẫu đều theo chiều dài; phần tử cuối trùng phần tử đầu
    private val centers: List<Vec>
    private val normals: List<Vec>

    /** Chỗ đường chờ trái và phải nhập vào băng, tính bằng hàng. */
    val leftEntry: Float
    val rightEntry: Float
    private val queues: List<Path>

    private val point = Vec()
    private val normal = Vec()
    private val ahead = Vec()

    init {
        val outline = fromBottom(outline(rows * ROW_PITCH))
        val shift = BOTTOM - HALF_WIDTH - outline.maxOf { it.z }
        centers = resample(outline).map { Vec(it.x, it.z + shift) }
        normals = List(SAMPLES + 1) { i ->
            // Tiếp tuyến lấy rộng một chút để người ở góc cua xoay êm
            val from = centers[(i - SMOOTHING + SAMPLES) % SAMPLES]
            val to = centers[(i + SMOOTHING) % SAMPLES]
            val length = dist(from.x, from.z, to.x, to.z)
            Vec((from.z - to.z) / length, (to.x - from.x) / length)
        }
        leftEntry = rowFacing(LEFT_ENTRY_ANGLE)
        rightEntry = rowFacing(RIGHT_ENTRY_ANGLE)
        queues = listOf(queuePath(leftEntry, -QUEUE_X), queuePath(rightEntry, QUEUE_X))
    }

    /** Tim băng dài [length], đi ngược chiều kim đồng hồ trên màn hình. */
    private fun outline(length: Float): List<Vec> {
        val corners = shape.corners
        if (corners.isEmpty()) {
            val unit = ellipse(1f)
            return ellipse(length / unit.indices.map { unit.stepTo(it) }.sum())
        }
        val round = 2 * PI.toFloat()
        val radius = if (corners.size == 1) length / round else min(CORNER_RADIUS, length / round * MAX_ROUND_PART)
        val coreLength = corners.indices.map { i ->
            val next = corners[(i + 1) % corners.size]
            dist(corners[i].first, corners[i].second, next.first, next.second)
        }.sum()
        val scale = if (coreLength > 0f) (length - round * radius) / coreLength else 0f
        return List(OUTLINE_POINTS) {
            // Lệch nửa bước để không có hướng nào vuông góc đúng với một cạnh
            val angle = (it + 0.5f) * round / OUTLINE_POINTS
            val c = cos(angle)
            val s = sin(angle)
            val (x, y) = corners.maxBy { (x, y) -> x * c + y * s }
            Vec(x * scale + c * radius, -(y * scale + s * radius))
        }
    }

    private fun ellipse(height: Float) = List(OUTLINE_POINTS) {
        val angle = (it + 0.5f) * 2 * PI.toFloat() / OUTLINE_POINTS
        Vec(cos(angle) * height * OVAL_RATIO, -sin(angle) * height)
    }

    private fun List<Vec>.stepTo(i: Int): Float {
        val next = this[(i + 1) % size]
        return dist(this[i].x, this[i].z, next.x, next.z)
    }

    /** Xoay danh sách điểm cho bắt đầu đúng giữa đáy: chỗ duy nhất đường bao đi qua x = 0 từ trái sang phải. */
    private fun fromBottom(points: List<Vec>): List<Vec> {
        val last = points.indices.first { points[it].x < 0f && points[(it + 1) % points.size].x >= 0f }
        val a = points[last]
        val b = points[(last + 1) % points.size]
        val bottom = Vec(0f, a.z + (b.z - a.z) * -a.x / (b.x - a.x))
        return listOf(bottom) + List(points.size) { points[(last + 1 + it) % points.size] }
    }

    /** [SAMPLES] + 1 điểm cách đều nhau trên đường bao khép kín. */
    private fun resample(points: List<Vec>): List<Vec> {
        val length = points.indices.map { points.stepTo(it) }.sum()
        var i = 0
        var passed = 0f
        return List(SAMPLES + 1) { n ->
            val target = length * n / SAMPLES
            while (i < points.size - 1 && passed + points.stepTo(i) < target) passed += points.stepTo(i++)
            val a = points[i]
            val b = points[(i + 1) % points.size]
            val step = points.stepTo(i)
            val t = if (step > 0f) (target - passed) / step else 0f
            Vec(a.x + (b.x - a.x) * t, a.z + (b.z - a.z) * t)
        }
    }

    /** Hàng có pháp tuyến gần hướng [angle] nhất (0 = phải, 90 = trên). */
    private fun rowFacing(angle: Float): Float {
        val x = cos(angle * Layout.DEG)
        val z = -sin(angle * Layout.DEG)
        return (0 until SAMPLES).maxBy { normals[it].x * x + normals[it].z * z } * rows / SAMPLES.toFloat()
    }

    /** Đường chờ đi thẳng ra khỏi băng tại hàng [entry] rồi rẽ lên theo cột [x]. */
    private fun queuePath(entry: Float, x: Float): Path {
        locate(entry)
        val toColumn = (x - point.x) / normal.x
        return Path(
            listOf(
                Vec(point.x + normal.x * QUEUE_GAP, point.z + normal.z * QUEUE_GAP),
                Vec(x, point.z + normal.z * toColumn - 1.5f),
                Vec(x, QUEUE_END_Z)
            ),
            cornerRadius = 7f
        )
    }

    /** Đặt [point] lên tim băng và [normal] theo hướng ra ngoài tại hàng [row]. */
    private fun locate(row: Float) {
        val sample = ((row % rows + rows) % rows) / rows * SAMPLES
        val i = sample.toInt().coerceAtMost(SAMPLES - 1)
        val t = sample - i
        point.set(mix(centers[i].x, centers[i + 1].x, t), mix(centers[i].z, centers[i + 1].z, t))
        normal.set(mix(normals[i].x, normals[i + 1].x, t), mix(normals[i].z, normals[i + 1].z, t))
    }

    /** Như [locate] nhưng cho đường chờ [side], cách đầu đường [distance]; [normal] hướng sang trái người đang đi vào. */
    private fun locateInQueue(side: Int, distance: Float) {
        queues[side].pointAt(distance, point)
        queues[side].pointAt(distance + 0.3f, ahead)
        val length = dist(point.x, point.z, ahead.x, ahead.z)
        normal.set((point.z - ahead.z) / length, (ahead.x - point.x) / length)
    }

    /** Đặt [out] vào chỗ người thứ [seat] của cặp ở làn [lane]. Trả về góc quay mặt theo chiều chạy. */
    fun place(row: Float, lane: Int, seat: Int, out: Vec): Float {
        locate(row)
        val offset = offset(lane, seat)
        out.set(point.x + normal.x * offset, point.z + normal.z * offset)
        return PI.toFloat() - atan2(-normal.z, normal.x)
    }

    /** Như [place] nhưng cho hàng thứ [row] của đường chờ [side], tính từ băng trở ra. */
    fun placeInQueue(side: Int, row: Float, lane: Int, seat: Int, out: Vec): Float {
        locateInQueue(side, row * QUEUE_PITCH)
        val offset = offset(lane, seat) * if (side == 0) 1 else -1
        out.set(point.x + normal.x * offset, point.z + normal.z * offset)
        return atan2(-normal.z, -normal.x)
    }

    private fun offset(lane: Int, seat: Int) = (lane * Layout.PAIR_SIZE + seat - 1.5f) * SEAT_GAP

    /** Điểm cách tim băng [offset] tại mẫu thứ [sample], để vẽ mặt đất. */
    fun edge(sample: Int, offset: Float) =
        Vec(centers[sample].x + normals[sample].x * offset, centers[sample].z + normals[sample].z * offset)

    /** Điểm cách tim đường chờ [side] một khoảng [offset], cách băng [distance]. */
    fun queueEdge(side: Int, distance: Float, offset: Float): Vec {
        locateInQueue(side, distance)
        return Vec(point.x + normal.x * offset, point.z + normal.z * offset)
    }

    companion object {
        /** Số mẫu chia đều quanh băng. */
        const val SAMPLES = 480
        const val HALF_WIDTH = 3f

        /** Mép dưới của băng, chỗ khách ra cửa. */
        const val BOTTOM = -22.3f

        private const val ROW_PITCH = 1.85f
        private const val QUEUE_PITCH = 1.5f
        private const val SEAT_GAP = 1.42f
        private const val CORNER_RADIUS = 3.9f
        private const val MAX_ROUND_PART = 0.86f
        private const val OVAL_RATIO = 1.36f
        private const val OUTLINE_POINTS = 1440
        private const val SMOOTHING = 6
        private const val LEFT_ENTRY_ANGLE = 158f
        private const val RIGHT_ENTRY_ANGLE = 22f
        private const val QUEUE_X = 16.4f
        private const val QUEUE_GAP = 4f
        private const val QUEUE_END_Z = -120f

        private fun mix(from: Float, to: Float, t: Float) = from + (to - from) * t
    }
}
