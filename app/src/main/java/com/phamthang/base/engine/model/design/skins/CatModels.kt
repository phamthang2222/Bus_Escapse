package com.phamthang.base.engine.model.design.skins

import com.badlogic.gdx.math.MathUtils.lerp
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.BusHull
import com.phamthang.base.engine.model.design.BusMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.DesignSkin
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** Skin CAT (Tabby Cat): xe buýt đầu mèo, bánh xe là bàn chân. */
internal object CatModels : DesignSkin("cat") {
    private const val ART_WIDTH = 168f
    private const val SMALL_UNIT = 0.02f

    /** Phần đuôi mèo thò ra sau trong hình nhìn từ trên. */
    private const val TAIL = 34f

    override fun shape(size: BusSize): DesignShape {
        val length = when (size) {
            BusSize.MINI -> 282f
            BusSize.SMALL -> 334f
            BusSize.BIG -> 417f
            BusSize.TRUCK -> 340f
        }
        val unit = if (size == BusSize.TRUCK) SMALL_UNIT * 2 else SMALL_UNIT
        return DesignShape(size, length, ART_WIDTH, unit, body = length - TAIL)
    }

    override fun build(mesh: MeshBuilder, size: BusSize) {
        val shape = shape(size)
        val body = shape.artLength - TAIL
        when (size) {
            BusSize.MINI -> CatMesh(mesh, shape, body, 2, listOf(47f, 204f))
            BusSize.SMALL -> CatMesh(mesh, shape, body, 4, listOf(47f, 256f))
            BusSize.BIG -> CatMesh(mesh, shape, body, 6, listOf(47f, 339f))
            BusSize.TRUCK -> CatMesh(mesh, shape, body, 4, listOf(47f, 217f, 266f))
        }.build()
    }

    override fun roofHeight(size: BusSize) = CatMesh.ROOF * shape(size).unit

    /** Mũi tên của xe ngắn nằm sát đuôi nên dấu phải lùi ra tận đuôi mèo. */
    override fun markFromTail(size: BusSize) = when (size) {
        BusSize.MINI -> -0.2f
        BusSize.SMALL -> 0.3f
        BusSize.BIG, BusSize.TRUCK -> 1.05f
    }
}

/** [body] là vị trí đuôi xe, [windowCount] là số cửa sổ mỗi bên, [axles] là vị trí các trục bánh tính từ mũi xe. */
private class CatMesh(
    mesh: MeshBuilder, shape: DesignShape, private val body: Float, private val windowCount: Int, private val axles: List<Float>
) : BusMesh(mesh, shape, hullOf(body)) {

    fun build() {
        shell()
        glass()
        for (side in SIDES) {
            windows(side)
            for (axle in axles) wheel(side, axle)
            lights(side)
        }
        head()
        mesh.limb(MeshBuilder.BARE)
        bumpers()
        tail()
        mesh.limb(0)
    }

    private fun glass() {
        mesh.solid(NAVY)
        patch(-0.74f, 0.74f, NOSE + 5f, 64f, 1.8f, 16, 9)
        mesh.limb(MeshBuilder.BARE)
        patch(-0.66f, 0.66f, body - 26f, body - 3f, 1.8f, 14, 6)
        mesh.limb(0)
    }

    private fun windows(side: Int) {
        sideWindows(side, 0.57f, 0.75f, 74f, body - 34f, windowCount)
        mesh.limb(MeshBuilder.BARE)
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
        disc(TYRE, 23f, 21f, 16)
        disc(CREAM, 13f, 21.8f, 12)
        disc(PINK, 7f, 22.6f, 8)
        mesh.limb(0).paint(1.03f)
        ball(side * 57f, 47f, axle, 19f, 17f, 27f, 6, 12)
        mesh.solid(CREAM)
        ball(side * 56.5f, 48.5f, axle - 9f, 17.4f, 17f, 19f, 6, 12)
    }

    private fun lights(side: Int) {
        mesh.solid(LAMP)
        ball(side * 33f, 53f, 17f, 11f, 13f, 12f, 6, 10)
        mesh.solid(RED)
        box(side * 42f, 45f, body - 3f, 14f, 22f, 8f, 3f)
    }

    private fun head() {
        mesh.paint(1.03f)
        ball(0f, 119f, 86f, 61f, 34f, 49f, 10, 22)
        mesh.solid(CREAM)
        ball(0f, 124f, 58f, 34f, 21f, 22f, 6, 14)
        for (side in SIDES) ear(side)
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
        mesh.solid(DARK)
        box(0f, 21f, body / 2, 108f, 14f, body - 66f, 4f)
        mesh.solid(STEEL)
        for ((end, inward) in listOf(NOSE - 1f to 1f, body - 1f to -1f)) {
            val bend = listOf(-56f to 26f, -42f to 7f, -22f to 0f, 0f to 0f, 22f to 0f, 42f to 7f, 56f to 26f)
            tube(bend.map { (across, back) -> at(across, 29f, end + inward * back) }, 6, 8) { 6f }
        }
        mesh.solid(DARK)
        box(0f, 42f, NOSE, 46f, 14f, 6f, 2f)
        mesh.solid(CREAM)
        box(0f, 40f, body, 32f, 18f, 5f, 2f)
        for (side in SIDES) for (end in floatArrayOf(NOSE + 8f, body - 9f)) ball(side * 44f, 22f, end, 15f, 9f, 8f, 5, 10)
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
            tube(path, 10, if (part.second == 2) rings * 2 else rings, part.first, next.first) { TAIL_RADIUS }
        }
        val tip = path.last()
        val r = TAIL_RADIUS * shape.unit
        mesh.sphere(tip.x, tip.y, tip.z, r, r, r, 6, 10)
    }

    companion object {
        const val ROOF = 132f
        private const val PINK = "FF8A92"
        private const val NOSE = 8f
        private const val TAIL_RADIUS = 11.5f

        private fun hullOf(body: Float) = BusHull(
            nose = NOSE, rear = body, roof = ROOF, belt = 54f,
            sideWidth = floatArrayOf(0f, 0f, .25f, 28f, .38f, 41f, .46f, 49f, .52f, 53f, .78f, 63f, .85f, 66f, .93f, 66.5f, 1f, 63f),
            sideHeight = floatArrayOf(0f, 132f, .25f, 131.3f, .38f, 128f, .46f, 121f, .52f, 111f, .78f, 56f, .85f, 49f, .93f, 34f, 1f, 20f),
            frontSlope = floatArrayOf(0f, 54f, 5f, 58f, 14f, 78f, 32f, 108f, 50f, 130f, 58f, 132f),
            backSlope = floatArrayOf(0f, 56f, 6f, 84f, 14f, 112f, 22f, 127f, 30f, 132f),
            frontRound = 36f, backRound = 42f
        )
    }
}
