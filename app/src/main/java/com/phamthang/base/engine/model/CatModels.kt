package com.phamthang.base.engine.model

import com.badlogic.gdx.math.MathUtils.lerp
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.render.MeshBuilder
import com.phamthang.base.engine.render.RoofArt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bốn cỡ xe của skin CAT (Tabby Cat). Khối 3D dựng theo hình chiếu trong Figma, còn mặt mèo, vằn, mũi tên
 * lấy từ hình nhìn từ trên dán lên, xem [RoofArt].
 */
internal object CatModels {
    val EXHAUST = Exhaust(across = 2.3f, forward = -5.9f, height = 1.2f)

    fun model(size: BusSize): MeshBuilder = MeshBuilder().also { CatMesh(it, CatShape.of(size)).build() }

    fun art(size: BusSize): RoofArt {
        val shape = CatShape.of(size)
        return RoofArt("game/cat/${size.name.lowercase()}.png", shape.z(shape.artLength), shape.z(0f), CatShape.ART_WIDTH * shape.unit)
    }

    fun roofHeight(size: BusSize) = CatShape.ROOF * CatShape.of(size).unit

    /** Mũi tên của xe ngắn nằm sát đuôi nên dấu phải lùi ra tận đuôi mèo. */
    fun markFromTail(size: BusSize) = when (size) {
        BusSize.MINI -> -0.2f
        BusSize.SMALL -> 0.3f
        BusSize.BIG, BusSize.TRUCK -> 1.05f
    }
}

/**
 * Kích thước một cỡ xe, tính bằng px trong Figma (khung cao 168 px): [artLength] là chiều dài khung hình, gồm cả đuôi;
 * [windows] là số cửa sổ mỗi bên; [axles] là vị trí các trục bánh tính từ mũi xe; [unit] là số đơn vị sân chơi trên 1 px.
 */
private class CatShape(size: BusSize, val artLength: Float, val windows: Int, val axles: List<Float>, val unit: Float) {
    val body = artLength - TAIL

    /** Xe 4 và 6 chỗ trong thiết kế dài hơn ô xe trong game nên phải co lại theo chiều dài. */
    private val squash = min(1f, size.length / (body * unit))

    /** Vị trí dọc xe của điểm cách mũi [s] px. */
    fun z(s: Float) = (s - body / 2) * unit * squash
    fun depth(d: Float) = d * unit * squash

    companion object {
        const val ART_WIDTH = 168f
        const val ROOF = 132f
        private const val TAIL = 34f
        private const val SMALL_UNIT = 0.02f

        fun of(size: BusSize) = when (size) {
            BusSize.MINI -> CatShape(size, 282f, 2, listOf(47f, 204f), SMALL_UNIT)
            BusSize.SMALL -> CatShape(size, 334f, 4, listOf(47f, 256f), SMALL_UNIT)
            BusSize.BIG -> CatShape(size, 417f, 6, listOf(47f, 339f), SMALL_UNIT)
            BusSize.TRUCK -> CatShape(size, 340f, 4, listOf(47f, 217f, 266f), SMALL_UNIT * 2)
        }
    }
}

/** Dựng khối của một xe. Mọi số đo là px trong Figma: ngang tính từ giữa xe, cao từ mặt đất, dọc từ mũi xe. */
private class CatMesh(private val mesh: MeshBuilder, private val shape: CatShape) {
    private val body = shape.body

    fun build() {
        hull()
        glass()
        for (side in intArrayOf(-1, 1)) {
            windows(side)
            for (axle in shape.axles) wheel(side, axle)
            lights(side)
        }
        head()
        mesh.limb(MeshBuilder.BARE)
        bumpers()
        tail()
        mesh.limb(0)
    }

    private fun at(across: Float, height: Float, along: Float) =
        Vector3(across * shape.unit, height * shape.unit, shape.z(along))

    private fun ball(across: Float, height: Float, along: Float, ra: Float, rh: Float, rs: Float, rings: Int, segments: Int) {
        val p = at(across, height, along)
        mesh.sphere(p.x, p.y, p.z, ra * shape.unit, rh * shape.unit, shape.depth(rs), rings, segments)
    }

    private fun box(across: Float, height: Float, along: Float, w: Float, h: Float, d: Float, radius: Float) {
        val p = at(across, height, along)
        mesh.roundedBox(p.x, p.y, p.z, w * shape.unit, h * shape.unit, shape.depth(d), radius * shape.unit, 1)
    }

    /** Điểm trên vỏ xe: [t] chạy từ mép dưới bên trái (-1) qua giữa nóc (0) sang mép dưới bên phải (1). */
    private fun hullPoint(t: Float, along: Float): Vector3 {
        val u = abs(t)
        val front = along - NOSE
        val back = body - along
        val height = table(u, SIDE_HEIGHT)
        val top = min(table(front, FRONT_SLOPE), table(back, BACK_SLOPE))
        val narrow = roundEnd(front, 36f) * roundEnd(back, 42f)
        return at(
            sign(t) * table(u, SIDE_WIDTH) * narrow,
            if (height <= BELT) height else BELT + (height - BELT) * (top - BELT) / (CatShape.ROOF - BELT),
            along
        )
    }

    /** Hai đầu xe bo tròn khi nhìn từ trên. */
    private fun roundEnd(distance: Float, radius: Float): Float {
        val t = 1f - (distance / radius).coerceIn(0f, 1f)
        return END_WIDTH + (1f - END_WIDTH) * sqrt(1f - t * t)
    }

    private fun core(p: Vector3) = at(0f, 45f, 0f).also { it.z = p.z.coerceIn(shape.z(60f), shape.z(body - 40f)) }

    private fun hull() {
        val stops = floatArrayOf(0f, NOSE, .34f, 66f, .66f, body - 34f, 1f, body)
        val shades = floatArrayOf(0f, 1.05f, .42f, 1.15f, .5f, .95f, .76f, .95f, .84f, 1.12f, 1f, .8f)
        mesh.surface(24, 18, ::core, shade = { u -> mesh.paint(table(abs(u * 2 - 1), shades)) }) { u, v ->
            hullPoint(u * 2 - 1, table(v, stops))
        }
        // Bịt hai đầu
        mesh.paint(0.98f)
        for (end in floatArrayOf(NOSE, body)) {
            val center = at(0f, 40f, end)
            mesh.surface(12, 1, { center.cpy().also { it.z = 0f } }) { u, v -> center.cpy().lerp(hullPoint(u * 2 - 1, end), v) }
        }
    }

    /** Miếng dán trên vỏ xe. */
    private fun patch(t0: Float, t1: Float, s0: Float, s1: Float, lift: Float, across: Int, along: Int) =
        mesh.surface(across, along, ::core, lift * shape.unit) { u, v -> hullPoint(lerp(t0, t1, u), lerp(s0, s1, v)) }

    private fun glass() {
        mesh.solid(NAVY)
        patch(-0.74f, 0.74f, NOSE + 5f, 64f, 1.8f, 16, 9)
        mesh.limb(MeshBuilder.BARE)
        patch(-0.66f, 0.66f, body - 26f, body - 3f, 1.8f, 14, 6)
        mesh.limb(0)
    }

    private fun windows(side: Int) {
        val from = 74f
        val step = (body - 34f - from) / shape.windows
        mesh.limb(MeshBuilder.BARE).solid("121A33")
        patch(side * 0.54f, side * 0.775f, from, body - 34f, 0.6f, 2, 2)
        for (i in 0 until shape.windows) {
            val start = from + step * i
            mesh.solid("2A5788")
            patch(side * 0.57f, side * 0.75f, start + 2.5f, start + step - 2.5f, 1.1f, 1, 1)
            mesh.solid("5FA6D8")
            patch(side * 0.59f, side * 0.73f, start + step * 0.45f, start + step * 0.75f, 1.5f, 1, 1)
        }
        mesh.solid(CREAM)
        patch(side * 0.80f, side * 0.825f, 70f, body - 14f, 0.6f, 1, 2)
        mesh.solid(STEEL)
        patch(side * 0.90f, side * 0.96f, NOSE + 4f, body - 4f, 1.2f, 1, 8)
        mesh.limb(0)
    }

    /** Bánh xe và bàn chân mèo làm chắn bùn. */
    private fun wheel(side: Int, axle: Float) {
        val hub = at(side * 66f, 23f, axle)
        fun disc(hex: String, radius: Float, width: Float, segments: Int) =
            mesh.solid(hex).wheel(hub.x, hub.y, hub.z, radius * shape.unit, width * shape.unit, segments)
        mesh.limb(MeshBuilder.BARE)
        disc("12172B", 23f, 21f, 16)
        disc(CREAM, 13f, 21.8f, 12)
        disc(PINK, 7f, 22.6f, 8)
        mesh.limb(0).paint(1.03f)
        ball(side * 57f, 47f, axle, 19f, 17f, 27f, 6, 12)
        mesh.solid(CREAM)
        ball(side * 56.5f, 48.5f, axle - 9f, 17.4f, 17f, 19f, 6, 12)
    }

    private fun lights(side: Int) {
        mesh.solid("FFE56A")
        ball(side * 33f, 53f, 17f, 11f, 13f, 12f, 6, 10)
        mesh.solid("F0202A")
        box(side * 42f, 45f, body - 3f, 14f, 22f, 8f, 3f)
    }

    private fun head() {
        mesh.paint(1.03f)
        ball(0f, 119f, 86f, 61f, 34f, 49f, 10, 22)
        mesh.solid(CREAM)
        ball(0f, 124f, 58f, 34f, 21f, 22f, 6, 14)
        for (side in intArrayOf(-1, 1)) ear(side)
    }

    private fun ear(side: Int) {
        val root = at(side * 48f, 128f, 104f)
        val axis = at(side * 80f, 158f, 136f).sub(root)
        val length = axis.len()
        axis.nor()
        val normal = Vector3(0f, 0.8f, -0.6f).mulAdd(axis, -(0.8f * axis.y - 0.6f * axis.z)).nor()
        val across = Vector3(axis).crs(normal)

        /** Mặt tai hình giọt nước; [up] = 1 là mặt trước, -1 là mặt sau. */
        fun leaf(scale: Float, thickness: Float, lift: Float, up: Int) =
            mesh.surface(14, 3, { p -> Vector3(p).mulAdd(normal, -up.toFloat()) }) { u, r ->
                val angle = u * 2 * PI.toFloat()
                val rise = (1f - cos(angle)) / 2
                val middle = length * 0.36f
                val along = middle + (lerp(-8f * shape.unit, length, rise) - middle) * r * scale
                val half = 23f * shape.unit * sign(sin(angle)) * abs(sin(angle)).pow(0.8f) * (1f - 0.5f * rise)
                Vector3(root).mulAdd(axis, along).mulAdd(across, half * r * scale)
                    .mulAdd(normal, (up * thickness * sqrt(max(0f, 1f - r * r)) + lift) * shape.unit)
            }
        mesh.paint(1f)
        leaf(1f, 5f, 0f, 1)
        mesh.paint(0.75f)
        leaf(1f, 4f, 0f, -1)
        mesh.solid(PINK)
        leaf(0.68f, 1.5f, 4.6f, 1)
    }

    private fun bumpers() {
        mesh.solid("14142A")
        box(0f, 21f, body / 2, 108f, 14f, body - 66f, 4f)
        mesh.solid(STEEL)
        for ((end, inward) in listOf(NOSE - 1f to 1f, body - 1f to -1f)) {
            val bend = listOf(-56f to 26f, -42f to 7f, -22f to 0f, 0f to 0f, 22f to 0f, 42f to 7f, 56f to 26f)
            tube(bend.map { (across, back) -> at(across, 29f, end + inward * back) }, 6f, 6, 8)
        }
        mesh.solid("14142A")
        box(0f, 42f, NOSE, 46f, 14f, 6f, 2f)
        mesh.solid(CREAM)
        box(0f, 40f, body, 32f, 18f, 5f, 2f)
        for (side in intArrayOf(-1, 1)) for (end in floatArrayOf(NOSE + 8f, body - 9f)) ball(side * 44f, 22f, end, 15f, 9f, 8f, 5, 10)
    }

    /** Đuôi cuộn sát lưng xe: trong thiết kế đuôi vươn ra sau, nhưng ở bãi xe chật thì sẽ đè lên xe bên cạnh. */
    private fun tail() {
        val path = listOf(
            at(16f, 44f, body - 6f), at(26f, 66f, body), at(18f, 90f, body), at(-6f, 108f, body - 3f),
            at(-32f, 120f, body - 8f), at(-48f, 134f, body - 20f), at(-41f, 146f, body - 37f)
        )
        val rings = 3
        for ((part, next) in listOf(0f to 0, 0.2f to 1, 0.3f to 0, 0.42f to 1, 0.52f to 0, 0.62f to 2, 1f to 2).zipWithNext()) {
            when (part.second) {
                0 -> mesh.paint(1.05f)
                1 -> mesh.paint(0.88f, 0.64f, 0.45f)
                else -> mesh.solid(CREAM)
            }
            tube(path, TAIL_RADIUS, 10, if (part.second == 2) rings * 2 else rings, part.first, next.first)
        }
        val tip = path.last()
        val r = TAIL_RADIUS * shape.unit
        mesh.sphere(tip.x, tip.y, tip.z, r, r, r, 6, 10)
    }

    /** Ống tròn bán kính [radius] px uốn theo [path], lấy đoạn từ [from] tới [to]. */
    private fun tube(path: List<Vector3>, radius: Float, segments: Int, rings: Int, from: Float = 0f, to: Float = 1f) {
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
            center(t).mulAdd(a, cos(angle) * radius * shape.unit).mulAdd(b, sin(angle) * radius * shape.unit)
        }
    }

    /** Điểm trên đường gấp khúc [path] gần [p] nhất. */
    private fun nearest(p: Vector3, path: List<Vector3>): Vector3 = path.zipWithNext { a, b ->
        val step = Vector3(b).sub(a)
        Vector3(a).mulAdd(step, (Vector3(p).sub(a).dot(step) / step.len2()).coerceIn(0f, 1f))
    }.minBy { it.dst2(p) }

    /** Nội suy thẳng trong bảng (x, y) xếp theo x tăng dần. */
    private fun table(x: Float, points: FloatArray): Float {
        if (x <= points[0]) return points[1]
        for (i in 2 until points.size step 2) if (x <= points[i]) {
            return lerp(points[i - 1], points[i + 1], (x - points[i - 2]) / (points[i] - points[i - 2]))
        }
        return points.last()
    }

    private companion object {
        const val CREAM = "FFF3D0"
        const val NAVY = "16223F"
        const val PINK = "FF8A92"
        const val STEEL = "4F6B8C"
        const val NOSE = 8f

        /** Độ cao mép dưới kính; phía trên mép này hai đầu xe bắt đầu vát. */
        const val BELT = 54f
        const val END_WIDTH = 0.5f
        const val TAIL_RADIUS = 11.5f

        // Mặt cắt ngang: từ giữa nóc (0) ra tới mép dưới (1)
        val SIDE_WIDTH = floatArrayOf(0f, 0f, .25f, 28f, .38f, 41f, .46f, 49f, .52f, 53f, .78f, 63f, .85f, 66f, .93f, 66.5f, 1f, 63f)
        val SIDE_HEIGHT = floatArrayOf(0f, 132f, .25f, 131.3f, .38f, 128f, .46f, 121f, .52f, 111f, .78f, 56f, .85f, 49f, .93f, 34f, 1f, 20f)

        // Độ cao nóc theo khoảng cách tới mũi xe và đuôi xe
        val FRONT_SLOPE = floatArrayOf(0f, 54f, 5f, 58f, 14f, 78f, 32f, 108f, 50f, 130f, 58f, 132f)
        val BACK_SLOPE = floatArrayOf(0f, 56f, 6f, 84f, 14f, 112f, 22f, 127f, 30f, 132f)
    }
}
