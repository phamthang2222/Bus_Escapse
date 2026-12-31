package com.phamthang.base.domain.game.geometry

import com.phamthang.base.domain.game.bus.Bus
import kotlin.math.min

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
