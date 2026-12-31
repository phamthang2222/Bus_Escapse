package com.phamthang.base.engine.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.math.Vector3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** Một mặt cắt ngang của [MeshBuilder.loft] tại [z]. */
class Cut(val z: Float, val halfWidth: Float, val bottom: Float, val top: Float)

/**
 * Dựng mô hình 3D bằng code, không cần file mô hình.
 * Màu tạo bằng [paint] sẽ nhân với màu riêng của từng xe hoặc khách; màu tạo bằng [solid] giữ nguyên.
 */
class MeshBuilder {
    private val vertices = ArrayList<Float>()
    private val indices = ArrayList<Short>()
    private var color = 0f
    private var limb = 0f
    val count get() = vertices.size / FLOATS

    fun solid(hex: String) = apply {
        val c = Color.valueOf(hex)
        color = Color(c.r, c.g, c.b, 1f).toFloatBits()
    }

    fun paint(shade: Float = 1f) = apply { color = Color(shade, shade, shade, 0f).toFloatBits() }

    /** Màu nhân với màu xe nhưng lệch sắc, ví dụ vằn mèo ngả đậm hơn màu thân. */
    fun paint(r: Float, g: Float, b: Float) = apply { color = Color(r, g, b, 0f).toFloatBits() }

    /** Bộ phận cử động khi đi: ±1 là chân, ±2 là tay, 0 là đứng yên, [BARE] là chỗ không dán hình. */
    fun limb(id: Int) = apply { limb = id.toFloat() }

    private fun vertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float): Int {
        for (f in floatArrayOf(x, y, z, nx, ny, nz, color, limb)) vertices += f
        return count - 1
    }

    private fun triangle(a: Int, b: Int, c: Int) {
        indices += a.toShort()
        indices += b.toShort()
        indices += c.toShort()
    }

    /** Hộp bo góc có tâm (x, y, z). [steps] càng lớn thì góc càng mịn. */
    fun roundedBox(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, radius: Float, steps: Int = 2) = apply {
        val half = floatArrayOf(w / 2, h / 2, d / 2)
        // Chia mỗi cạnh thành phần bo, phần phẳng, phần bo
        fun cuts(axis: Int): FloatArray {
            val inner = half[axis] - radius
            val left = FloatArray(steps + 1) { -half[axis] + radius * (1 - cos(it / steps.toFloat() * HALF_PI)) }
            return if (inner <= 0.001f) FloatArray(2 * steps + 1) { if (it <= steps) left[it] else -left[2 * steps - it] }
            else FloatArray(2 * steps + 2) { if (it <= steps) left[it] else -left[2 * steps + 1 - it] }
        }
        for (axis in 0..2) for (side in intArrayOf(-1, 1)) {
            val u = (axis + 1) % 3
            val v = (axis + 2) % 3
            val us = cuts(u)
            val vs = cuts(v)
            val first = count
            for (cv in vs) for (cu in us) {
                val p = FloatArray(3)
                p[axis] = side * half[axis]
                p[u] = cu
                p[v] = cv
                val core = FloatArray(3) { p[it].coerceIn(-max(0f, half[it] - radius), max(0f, half[it] - radius)) }
                val n = FloatArray(3) { p[it] - core[it] }
                val len = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])
                for (i in 0..2) n[i] /= len
                vertex(
                    x + core[0] + n[0] * radius, y + core[1] + n[1] * radius, z + core[2] + n[2] * radius,
                    n[0], n[1], n[2]
                )
            }
            for (j in 0 until vs.size - 1) for (i in 0 until us.size - 1) {
                val a = first + j * us.size + i
                val b = a + 1
                val c = a + us.size
                val e = c + 1
                if (side > 0) { triangle(a, b, e); triangle(a, e, c) } else { triangle(a, e, b); triangle(a, c, e) }
            }
        }
    }

    fun sphere(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, rings: Int = 6, segments: Int = 10) = apply {
        val first = count
        for (j in 0..rings) for (i in 0..segments) {
            val a = j * PI.toFloat() / rings
            val b = i * 2 * PI.toFloat() / segments
            val nx = sin(a) * cos(b)
            val ny = cos(a)
            val nz = sin(a) * sin(b)
            vertex(x + nx * rx, y + ny * ry, z + nz * rz, nx, ny, nz)
        }
        for (j in 0 until rings) for (i in 0 until segments) {
            val a = first + j * (segments + 1) + i
            val c = a + segments + 1
            triangle(a, a + 1, c + 1)
            triangle(a, c + 1, c)
        }
    }

    /**
     * Thân cong nối các mặt cắt dọc trục z, mặt cắt đầu ở phía mũi xe.
     * [square] = 2 cho mặt cắt tròn, càng lớn càng vuông; [taper] thu hẹp dần lên phía trên.
     */
    fun loft(
        vararg cuts: Cut, x: Float = 0f, square: Float = 4f, taper: Float = 0f, smooth: Int = 3, segments: Int = 18
    ) = apply {
        val last = cuts.lastIndex.toFloat()
        val rings = cuts.lastIndex * smooth
        val angles = FloatArray(segments + 1) { (it + 0.5f) * 2 * PI.toFloat() / segments }

        /** Điểm trên thân tại mặt cắt thứ [t] (có thể nằm giữa hai mặt cắt) và góc [angle]. */
        fun point(t: Float, angle: Float): Vector3 {
            val cut = cutAt(cuts, t)
            val px = roundedAxis(cos(angle), square)
            val py = roundedAxis(sin(angle), square)
            val halfHeight = (cut.top - cut.bottom) / 2
            return Vector3(
                x + px * cut.halfWidth * (1f - taper * (py + 1) / 2), cut.bottom + halfHeight * (1 + py), cut.z
            )
        }

        val first = count
        for (ring in 0..rings) {
            val t = ring.toFloat() / smooth
            for (angle in angles) {
                val p = point(t, angle)
                val around = point(t, angle + LOFT_STEP).sub(point(t, angle - LOFT_STEP))
                val along = point(min(t + LOFT_STEP, last), angle).sub(point(max(t - LOFT_STEP, 0f), angle))
                val n = around.crs(along).nor()
                vertex(p.x, p.y, p.z, n.x, n.y, n.z)
            }
        }
        for (ring in 0 until rings) for (i in 0 until segments) {
            val a = first + ring * (segments + 1) + i
            val c = a + segments + 1
            triangle(a, a + 1, c + 1)
            triangle(a, c + 1, c)
        }
        // Bịt hai đầu
        for (end in intArrayOf(-1, 1)) {
            val cut = if (end < 0) cuts.first() else cuts.last()
            val center = vertex(x, (cut.bottom + cut.top) / 2, cut.z, 0f, 0f, end.toFloat())
            for (angle in angles) {
                val p = point(if (end < 0) 0f else last, angle)
                vertex(p.x, p.y, p.z, 0f, 0f, end.toFloat())
            }
            for (i in 1..segments) {
                if (end < 0) triangle(center, center + i + 1, center + i) else triangle(center, center + i, center + i + 1)
            }
        }
    }

    /**
     * Mặt cong tùy ý: [point] nhận (u, v) trong 0..1. Mặt ngoài hướng ra xa điểm lõi [core];
     * [lift] nâng mặt lên theo pháp tuyến để dán lên mặt khác, [shade] đổi màu theo u.
     */
    fun surface(
        us: Int, vs: Int, core: (Vector3) -> Vector3, lift: Float = 0f, shade: ((Float) -> Unit)? = null,
        point: (Float, Float) -> Vector3
    ) = apply {
        val first = count
        for (j in 0..vs) for (i in 0..us) {
            val u = i / us.toFloat()
            val v = j / vs.toFloat()
            val p = point(u, v)
            val outward = Vector3(p).sub(core(p))
            val n = point(min(u + SURFACE_STEP, 1f), v).sub(point(max(u - SURFACE_STEP, 0f), v))
                .crs(point(u, min(v + SURFACE_STEP, 1f)).sub(point(u, max(v - SURFACE_STEP, 0f))))
            if (n.isZero(1e-9f)) n.set(outward) else if (n.dot(outward) < 0f) n.scl(-1f)
            n.nor()
            shade?.invoke(u)
            vertex(p.x + n.x * lift, p.y + n.y * lift, p.z + n.z * lift, n.x, n.y, n.z)
        }
        for (j in 0 until vs) for (i in 0 until us) {
            val a = first + j * (us + 1) + i
            facing(a, a + 1, a + us + 2)
            facing(a, a + us + 2, a + us + 1)
        }
    }

    /** Tam giác có chiều khớp với pháp tuyến ở đỉnh. */
    private fun facing(a: Int, b: Int, c: Int) {
        fun at(i: Int, from: Int) = (i * FLOATS + from).let { Vector3(vertices[it], vertices[it + 1], vertices[it + 2]) }
        val n = at(b, 0).sub(at(a, 0)).crs(at(c, 0).sub(at(a, 0)))
        if (n.dot(at(a, 3).add(at(b, 3)).add(at(c, 3))) >= 0f) triangle(a, b, c) else triangle(a, c, b)
    }

    private fun roundedAxis(value: Float, square: Float) = sign(value) * abs(value).pow(2f / square)

    /** Mặt cắt nội suy; đáy và đỉnh đi theo đường cong trơn không vượt quá các mặt cắt hai bên. */
    private fun cutAt(cuts: Array<out Cut>, t: Float): Cut {
        val i = t.toInt().coerceIn(0, cuts.size - 2)
        val f = t - i
        val a = cuts[i]
        val b = cuts[i + 1]
        val before = cuts[max(i - 1, 0)]
        val after = cuts[min(i + 2, cuts.lastIndex)]
        return Cut(
            z = a.z + (b.z - a.z) * f,
            halfWidth = curve(before.halfWidth, a.halfWidth, b.halfWidth, after.halfWidth, f),
            bottom = curve(before.bottom, a.bottom, b.bottom, after.bottom, f),
            top = curve(before.top, a.top, b.top, after.top, f)
        )
    }

    private fun curve(before: Float, a: Float, b: Float, after: Float, f: Float): Float {
        fun slope(u: Float, v: Float) = if (u * v <= 0f) 0f else 2 * u * v / (u + v)
        val from = slope(a - before, b - a)
        val to = slope(b - a, after - b)
        val f2 = f * f
        val f3 = f2 * f
        return (2 * f3 - 3 * f2 + 1) * a + (f3 - 2 * f2 + f) * from + (3 * f2 - 2 * f3) * b + (f3 - f2) * to
    }

    /** Bánh xe: trụ nằm dọc trục x. */
    fun wheel(x: Float, y: Float, z: Float, radius: Float, width: Float, segments: Int = 14) = apply {
        for (side in intArrayOf(-1, 1)) {
            val center = vertex(x + side * width / 2, y, z, side.toFloat(), 0f, 0f)
            for (i in 0..segments) {
                val a = i * 2 * PI.toFloat() / segments
                vertex(x + side * width / 2, y + cos(a) * radius, z + sin(a) * radius, side.toFloat(), 0f, 0f)
            }
            for (i in 1..segments) {
                if (side > 0) triangle(center, center + i, center + i + 1) else triangle(center, center + i + 1, center + i)
            }
        }
        val first = count
        for (i in 0..segments) {
            val a = i * 2 * PI.toFloat() / segments
            for (side in intArrayOf(-1, 1)) {
                vertex(x + side * width / 2, y + cos(a) * radius, z + sin(a) * radius, 0f, cos(a), sin(a))
            }
        }
        for (i in 0 until segments) {
            val a = first + i * 2
            triangle(a, a + 2, a + 3)
            triangle(a, a + 3, a + 1)
        }
    }

    /** Trụ đứng từ độ cao [bottom] tới [top], đáy hình bầu dục. */
    fun column(x: Float, bottom: Float, top: Float, z: Float, rx: Float, rz: Float, segments: Int = 18) = apply {
        val center = vertex(x, top, z, 0f, 1f, 0f)
        for (i in 0..segments) {
            val a = i * 2 * PI.toFloat() / segments
            vertex(x + cos(a) * rx, top, z + sin(a) * rz, 0f, 1f, 0f)
        }
        for (i in 1..segments) facing(center, center + i, center + i + 1)
        val first = count
        for (i in 0..segments) {
            val a = i * 2 * PI.toFloat() / segments
            for (y in floatArrayOf(bottom, top)) vertex(x + cos(a) * rx, y, z + sin(a) * rz, cos(a), 0f, sin(a))
        }
        for (i in 0 until segments) {
            val a = first + i * 2
            facing(a, a + 2, a + 3)
            facing(a, a + 3, a + 1)
        }
    }

    /** Khối có mặt trên là đa giác lồi [top] (có thể nghiêng), mặt bên thẳng đứng xuống độ cao [bottom]. */
    fun prism(bottom: Float, top: List<Vector3>) = apply {
        val n = Vector3(top[1]).sub(top[0]).crs(Vector3(top[2]).sub(top[0])).nor()
        if (n.y < 0f) n.scl(-1f)
        val first = count
        for (p in top) vertex(p.x, p.y, p.z, n.x, n.y, n.z)
        for (i in 1 until top.lastIndex) facing(first, first + i, first + i + 1)
        val middle = top.fold(Vector3()) { sum, p -> sum.add(p) }.scl(1f / top.size)
        for (i in top.indices) {
            val a = top[i]
            val b = top[(i + 1) % top.size]
            val side = Vector3(b.z - a.z, 0f, a.x - b.x).nor()
            if (side.dot(Vector3(a).sub(middle)) < 0f) side.scl(-1f)
            val from = count
            for (p in listOf(a, b)) for (y in floatArrayOf(bottom, p.y)) vertex(p.x, y, p.z, side.x, side.y, side.z)
            facing(from, from + 2, from + 3)
            facing(from, from + 3, from + 1)
        }
    }

    /** Đa giác lồi nằm phẳng, nhìn từ trên xuống. Các điểm (x, z) theo thứ tự bất kỳ chiều nào. */
    fun flat(y: Float, vararg xz: Float) = apply {
        val n = xz.size / 2
        val first = count
        for (i in 0 until n) vertex(xz[2 * i], y, xz[2 * i + 1], 0f, 1f, 0f)
        for (i in 1 until n - 1) {
            val cross = (xz[2 * i] - xz[0]) * (xz[2 * i + 3] - xz[1]) - (xz[2 * i + 1] - xz[1]) * (xz[2 * i + 2] - xz[0])
            if (cross < 0) triangle(first, first + i, first + i + 1) else triangle(first, first + i + 1, first + i)
        }
    }

    fun rect(x0: Float, z0: Float, x1: Float, z1: Float, y: Float = 0f) = flat(y, x0, z0, x1, z0, x1, z1, x0, z1)

    /** Dải cong giữa hai bán kính, góc tính từ hướng xuống màn hình, dương sang phải. */
    fun arc(cx: Float, cz: Float, inner: Float, outer: Float, from: Float, to: Float, steps: Int = 48) = apply {
        for (i in 0 until steps) {
            val a = from + (to - from) * i / steps
            val b = from + (to - from) * (i + 1) / steps
            flat(
                0f, cx + sin(a) * inner, cz + cos(a) * inner, cx + sin(a) * outer, cz + cos(a) * outer,
                cx + sin(b) * outer, cz + cos(b) * outer, cx + sin(b) * inner, cz + cos(b) * inner
            )
        }
    }

    fun disc(cx: Float, cz: Float, radius: Float, y: Float = 0f) = apply {
        val points = FloatArray(48) {
            val a = (it / 2) * 2 * PI.toFloat() / 24
            if (it % 2 == 0) cx + cos(a) * radius else cz + sin(a) * radius
        }
        flat(y, *points)
    }

    /** Số bản sao nhiều nhất ghép được vào một mesh, không quá [wanted]. */
    fun copiesUpTo(wanted: Int) = (MAX_VERTICES / count).coerceIn(1, wanted)

    /** Nhân bản mô hình [copies] lần trong một mesh để vẽ nhiều vật bằng một lệnh vẽ. */
    fun build(copies: Int = 1): Mesh {
        val n = count
        require(n * copies <= MAX_VERTICES) { "Mesh quá lớn: $n đỉnh x $copies" }
        val stride = FLOATS + 1
        val v = FloatArray(n * copies * stride)
        val idx = ShortArray(indices.size * copies)
        for (c in 0 until copies) {
            for (i in 0 until n) {
                for (f in 0 until FLOATS) v[(c * n + i) * stride + f] = vertices[i * FLOATS + f]
                v[(c * n + i) * stride + FLOATS] = c.toFloat()
            }
            for (i in indices.indices) idx[c * indices.size + i] = (indices[i] + c * n).toShort()
        }
        return Mesh(
            true, n * copies, idx.size,
            VertexAttribute(Usage.Position, 3, "a_position"),
            VertexAttribute(Usage.Normal, 3, "a_normal"),
            VertexAttribute(Usage.ColorPacked, 4, "a_color"),
            VertexAttribute(Usage.Generic, 1, "a_limb"),
            VertexAttribute(Usage.Generic, 1, "a_index1", 1)
        ).apply {
            setVertices(v)
            setIndices(idx)
        }
    }

    companion object {
        /** Mã [limb] cho phần xe giữ màu riêng, không lấy màu từ [RoofArt]. */
        const val BARE = 3
        private const val FLOATS = 8
        private const val MAX_VERTICES = 32767
        private const val SURFACE_STEP = 0.01f
        private const val LOFT_STEP = 0.12f
        private const val HALF_PI = (PI / 2).toFloat()
    }
}
