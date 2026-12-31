package com.phamthang.base.domain.game

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min

/** Hình chữ nhật xoay trên mặt đất, dùng để xét va chạm. */
class Box(val x: Float, val z: Float, val angle: Float, val halfWidth: Float, val halfLength: Float) {
    private val fx = forwardX(angle)
    private val fz = forwardZ(angle)

    /** Hai hình rời nhau khi có một trục cạnh nào đó tách được chúng. */
    fun overlaps(o: Box): Boolean =
        !separated(o, fx, fz) && !separated(o, -fz, fx) &&
            !separated(o, o.fx, o.fz) && !separated(o, -o.fz, o.fx)

    fun contains(px: Float, pz: Float, margin: Float = 0f): Boolean {
        val dx = px - x
        val dz = pz - z
        return abs(dx * fx + dz * fz) <= halfLength + margin && abs(dx * -fz + dz * fx) <= halfWidth + margin
    }

    /** Bốn góc trên mặt đất, đi vòng quanh hình. */
    fun corners(): List<Vec> = listOf(1f to 1f, 1f to -1f, -1f to -1f, -1f to 1f).map { (front, side) ->
        val along = front * halfLength
        val across = side * halfWidth
        Vec(x + fx * along - fz * across, z + fz * along + fx * across)
    }

    private fun separated(o: Box, ax: Float, az: Float): Boolean =
        abs((o.x - x) * ax + (o.z - z) * az) >= radius(ax, az) + o.radius(ax, az)

    private fun radius(ax: Float, az: Float): Float =
        halfLength * abs(fx * ax + fz * az) + halfWidth * abs(-fz * ax + fx * az)
}

/** Đường đi gồm nhiều đoạn thẳng, các góc được bo tròn, lấy mẫu theo chiều dài. */
class Path(corners: List<Vec>, cornerRadius: Float = 3.2f) {
    private val points = ArrayList<Vec>()
    private val distances: FloatArray
    val length: Float

    init {
        val pts = corners.filterIndexed { i, p -> i == 0 || dist(p.x, p.z, corners[i - 1].x, corners[i - 1].z) > 0.05f }
        points += pts.first()
        for (i in 1 until pts.size - 1) addCorner(pts[i - 1], pts[i], pts[i + 1], cornerRadius)
        points += pts.last()
        distances = FloatArray(points.size)
        for (i in 1 until points.size) {
            distances[i] = distances[i - 1] + dist(points[i].x, points[i].z, points[i - 1].x, points[i - 1].z)
        }
        length = distances.last()
    }

    private fun addCorner(a: Vec, b: Vec, c: Vec, radius: Float) {
        val ab = dist(a.x, a.z, b.x, b.z)
        val bc = dist(b.x, b.z, c.x, c.z)
        val r = min(radius, min(ab, bc) / 2f)
        val sx = b.x + (a.x - b.x) / ab * r
        val sz = b.z + (a.z - b.z) / ab * r
        val ex = b.x + (c.x - b.x) / bc * r
        val ez = b.z + (c.z - b.z) / bc * r
        for (i in 0..CORNER_STEPS) {
            val t = i / CORNER_STEPS.toFloat()
            val u = 1f - t
            points += Vec(u * u * sx + 2 * u * t * b.x + t * t * ex, u * u * sz + 2 * u * t * b.z + t * t * ez)
        }
    }

    /** Điểm cách đầu đường [s]; ngoài hai đầu thì kéo dài thẳng. */
    fun pointAt(s: Float, out: Vec) {
        var i = 1
        while (i < points.size - 1 && distances[i] < s) i++
        val a = points[i - 1]
        val b = points[i]
        val segment = distances[i] - distances[i - 1]
        val t = if (segment > 0f) (s - distances[i - 1]) / segment else 0f
        out.set(a.x + (b.x - a.x) * t, a.z + (b.z - a.z) * t)
    }

    /** Đặt xe lên đường: hai trục bánh cùng bám đường nên xe quay đầu tự nhiên. */
    fun place(bus: Bus, s: Float) {
        val axle = bus.size.length * 0.32f
        pointAt(s + axle, front)
        pointAt(s - axle, rear)
        bus.x = (front.x + rear.x) / 2f
        bus.z = (front.z + rear.z) / 2f
        bus.angle = headingOf(front.x - rear.x, front.z - rear.z)
    }

    private val front = Vec()
    private val rear = Vec()

    private companion object {
        const val CORNER_STEPS = 8
    }
}

/** Góc của hướng (dx, dz): 0 = lên, 90 = phải. */
internal fun headingOf(dx: Float, dz: Float) = atan2(dx, -dz) / Layout.DEG
