package com.phamthang.base.engine.model.design

import com.badlogic.gdx.math.MathUtils.lerp
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.engine.render.Cut
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Mặt cắt ngang của [DesignMesh.loft], tính bằng px và cách mép khung phía mũi [s]. */
internal class Section(val s: Float, val half: Float, val bottom: Float, val top: Float)

/** Góc của [DesignMesh.slab]: ngang [across], cách mép khung phía mũi [s], cao [top]. */
internal class Corner(val across: Float, val s: Float, val top: Float)

/** Dựng khối của một xe. Mọi số đo là px trong Figma, xem [DesignShape]. */
internal abstract class DesignMesh(protected val mesh: MeshBuilder, protected val shape: DesignShape) {

    protected fun tail(x: Float) = shape.tail(x)

    protected fun at(across: Float, height: Float, along: Float) =
        Vector3(across * shape.unit, height * shape.unit, shape.z(along))

    protected fun ball(across: Float, height: Float, along: Float, ra: Float, rh: Float, rs: Float, rings: Int, segments: Int) {
        val p = at(across, height, along)
        mesh.sphere(p.x, p.y, p.z, ra * shape.unit, rh * shape.unit, shape.depth(rs), rings, segments)
    }

    protected fun box(
        across: Float, height: Float, along: Float, w: Float, h: Float, d: Float, radius: Float, steps: Int = 1
    ) {
        val p = at(across, height, along)
        mesh.roundedBox(p.x, p.y, p.z, w * shape.unit, h * shape.unit, shape.depth(d), radius * shape.unit, steps)
    }

    /** Hộp đo theo mép: dọc xe từ [s0] tới [s1], cao từ [bottom] tới [top], rộng [half] về mỗi bên. */
    protected fun block(s0: Float, s1: Float, bottom: Float, top: Float, half: Float, radius: Float, steps: Int = 1) =
        box(0f, (bottom + top) / 2, (s0 + s1) / 2, half * 2, top - bottom, s1 - s0, radius, steps)

    /** Thân cong nối các mặt cắt, từ mũi xe tới đuôi. */
    protected fun loft(vararg sections: Section, square: Float, taper: Float = 0f, across: Float = 0f, smooth: Int = 3) {
        val u = shape.unit
        val cuts = Array(sections.size) { sections[it].run { Cut(shape.z(s), half * u, bottom * u, top * u) } }
        mesh.loft(*cuts, x = across * u, square = square, taper = taper, smooth = smooth)
    }

    /** Ống nằm dọc xe. */
    protected fun barrel(across: Float, height: Float, s0: Float, s1: Float, radius: Float) = loft(
        Section(s0, radius, height - radius, height + radius), Section(s1, radius, height - radius, height + radius),
        square = 2f, across = across, smooth = 1
    )

    protected fun column(across: Float, along: Float, bottom: Float, top: Float, radius: Float, segments: Int = 18) {
        val p = at(across, bottom, along)
        mesh.column(p.x, p.y, top * shape.unit, p.z, radius * shape.unit, shape.depth(radius), segments)
    }

    /** Tấm đa giác lồi, đáy phẳng ở độ cao [bottom]. */
    protected fun slab(bottom: Float, vararg corners: Corner) =
        mesh.prism(bottom * shape.unit, corners.map { at(it.across, it.top, it.s) })

    /** Bánh xe chạm đất, mặt trong cách giữa xe [inner], mặt ngoài [outer]. [hub] tô vành trong. */
    protected fun tyre(side: Int, along: Float, radius: Float, inner: Float, outer: Float, hub: () -> Unit = { mesh.paint(1f) }) {
        val center = at(side * (inner + outer) / 2, radius, along)
        fun disc(scale: Float, extra: Float, segments: Int) =
            mesh.wheel(center.x, center.y, center.z, radius * scale * shape.unit, (outer - inner + extra) * shape.unit, segments)
        mesh.limb(MeshBuilder.BARE).solid(TYRE)
        disc(1f, 0f, 16)
        mesh.solid(STEEL)
        disc(0.66f, 0.8f, 12)
        hub()
        disc(0.5f, 1.6f, 10)
        mesh.solid(CREAM)
        disc(0.2f, 2.4f, 8)
        mesh.limb(0)
    }

    /** Ống tròn uốn theo [path], bán kính [radius] px thay đổi theo vị trí 0..1, lấy đoạn từ [from] tới [to]. */
    protected fun tube(
        path: List<Vector3>, segments: Int, rings: Int, from: Float = 0f, to: Float = 1f, radius: (Float) -> Float
    ) {
        fun center(t: Float): Vector3 {
            val f = (t * path.lastIndex).coerceIn(0f, path.lastIndex - 0.001f)
            val i = f.toInt()
            val q = f - i
            val p0 = path[max(i - 1, 0)]
            val p1 = path[i]
            val p2 = path[i + 1]
            val p3 = path[min(i + 2, path.lastIndex)]
            // Đường cong Catmull-Rom
            return Vector3(p1).scl(1f - 2.5f * q * q + 1.5f * q * q * q)
                .mulAdd(p0, (-q + 2 * q * q - q * q * q) / 2)
                .mulAdd(p2, (q + 4 * q * q - 3 * q * q * q) / 2)
                .mulAdd(p3, (q * q * q - q * q) / 2)
        }
        mesh.surface(segments, rings, { p -> nearest(p, path) }) { u, v ->
            val t = lerp(from, to, v)
            val along = center(min(t + 0.01f, 1f)).sub(center(max(t - 0.01f, 0f))).nor()
            val a = Vector3(along.z, 0f, -along.x).nor()
            val b = Vector3(along).crs(a)
            val angle = u * 2 * PI.toFloat()
            val r = radius(t) * shape.unit
            center(t).mulAdd(a, cos(angle) * r).mulAdd(b, sin(angle) * r)
        }
    }

    /** Điểm trên đường gấp khúc [path] gần [p] nhất. */
    private fun nearest(p: Vector3, path: List<Vector3>): Vector3 = path.zipWithNext { a, b ->
        val step = Vector3(b).sub(a)
        Vector3(a).mulAdd(step, (Vector3(p).sub(a).dot(step) / step.len2()).coerceIn(0f, 1f))
    }.minBy { it.dst2(p) }

    /** Nội suy thẳng trong bảng (x, y) xếp theo x tăng dần. */
    protected fun table(x: Float, points: FloatArray): Float {
        if (x <= points[0]) return points[1]
        for (i in 2 until points.size step 2) if (x <= points[i]) {
            return lerp(points[i - 1], points[i + 1], (x - points[i - 2]) / (points[i] - points[i - 2]))
        }
        return points.last()
    }

    protected companion object {
        const val CREAM = "FFF3D0"
        const val NAVY = "16223F"
        const val DARK = "14142A"
        const val TYRE = "12172B"
        const val STEEL = "4F6B8C"
        const val SILVER = "A9C0D8"
        const val GOLD = "FFC02E"
        const val RED = "F0202A"
        const val LAMP = "FFE56A"
        val SIDES = intArrayOf(-1, 1)
    }
}
