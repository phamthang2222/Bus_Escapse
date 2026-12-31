package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Họa tiết của mặt đường, vẽ đè lên lớp màu trơn do [GroundModel] tô trước. */
internal class PavingModel(private val belt: Belt, private val hasTruck: Boolean, private val theme: MapTheme) {

    fun addTo(builder: MeshBuilder) = builder.run {
        when (theme.paving) {
            Paving.PLAIN -> Unit
            Paving.SLABS -> slabs()
            Paving.PETALS -> { slabs(); petals() }
            Paving.PLANKS -> { planks(); nails() }
            Paving.TRACKS -> tracks()
        }
    }

    /** Các đường ron: hai làn trên lối đi của khách, gạch so le trên đường xe chạy. */
    private fun MeshBuilder.slabs() {
        solid(theme.pavingColor)
        for (i in 0 until Belt.SAMPLES step BELT_SLAB) acrossBelt(i, i + 2)
        for (i in 0 until Belt.SAMPLES step BELT_STEP) alongBelt(i, i + BELT_STEP, -JOINT, JOINT)
        for (side in 0..1) {
            steps(SLAB_LENGTH) { onQueue(side, it, it + 2 * JOINT, -Belt.HALF_WIDTH, Belt.HALF_WIDTH) }
            steps(QUEUE_STEP) { onQueue(side, it, it + QUEUE_STEP, -JOINT, JOINT) }
        }
        val height = (Layout.ROAD_BOTTOM - Layout.ROAD_TOP) / SLAB_ROWS
        for (row in 0 until SLAB_ROWS) {
            val z = Layout.ROAD_TOP + row * height
            if (row > 0) rect(-ROAD_END, z - JOINT, ROAD_END, z + JOINT)
            var x = -ROAD_END + (row % 2) * SLAB_WIDTH / 2
            while (x < ROAD_END) { rect(x - JOINT, z, x + JOINT, z + height); x += SLAB_WIDTH }
        }
    }

    private fun MeshBuilder.petals() {
        // Hạt giống cố định để cánh hoa không nhảy chỗ khi dựng lại sân
        val random = Random(PETAL_SEED)
        repeat(PETAL_COUNT) {
            solid(if (it % 3 == 0) "FFD9E7" else "FFA9CB")
            val x = (random.nextFloat() * 2 - 1) * PETAL_SPREAD
            val z = Layout.ROAD_TOP + 0.6f + random.nextFloat() * (Layout.ROAD_BOTTOM - Layout.ROAD_TOP - 1.2f)
            val angle = random.nextFloat() * PI.toFloat()
            val c = cos(angle) * PETAL_LENGTH
            val s = sin(angle) * PETAL_LENGTH
            flat(0f, x + c, z + s, x - s / 2, z + c / 2, x - c, z - s, x + s / 2, z - c / 2)
        }
    }

    /** Ván sáng và ván sẫm xen kẽ, luôn nằm ngang hướng đi. */
    private fun MeshBuilder.planks() {
        solid(theme.pavingColor)
        for (i in 0 until Belt.SAMPLES step BELT_PLANK * 2) acrossBelt(i, i + BELT_PLANK)
        for (side in 0..1) steps(PLANK * 2) { onQueue(side, it, it + PLANK, -Belt.HALF_WIDTH, Belt.HALF_WIDTH) }
        var x = -ROAD_END
        while (x < ROAD_END) {
            rect(x, roadTopAt(x + ROAD_PLANK / 2), x + ROAD_PLANK, Layout.ROAD_BOTTOM)
            x += ROAD_PLANK * 2
        }
    }

    /** Mối nối và đinh trên từng tấm ván của đường xe chạy, rải lệch nhau. */
    private fun MeshBuilder.nails() {
        solid("5F4735")
        for (i in 0 until (2 * ROAD_END / ROAD_PLANK).toInt()) {
            val x = -ROAD_END + i * ROAD_PLANK
            val z = Layout.ROAD_TOP + 2.5f + i * 7 % 13
            for (side in intArrayOf(-1, 1)) {
                val nail = x + ROAD_PLANK / 2 + side * 0.35f
                rect(nail - 0.09f, z - 0.09f, nail + 0.09f, z + 0.09f)
            }
            rect(x, z + 0.3f, x + ROAD_PLANK, z + 0.42f)
        }
    }

    private fun MeshBuilder.tracks() {
        solid(theme.pavingColor)
        for (z in TRACKS) {
            var x = -ROAD_END
            while (x < ROAD_END) { rect(x, z - 0.28f, x + 0.54f, z + 0.28f); x += 0.7f }
        }
        for (side in 0..1) for (offset in floatArrayOf(-1.7f, 1.3f)) {
            steps(QUEUE_STEP) { onQueue(side, it, it + QUEUE_STEP, offset, offset + 0.4f) }
        }
    }

    /** Mép trên của đường tại [x], kể cả lối ra băng ở giữa và hốc đầu Truck. */
    private fun roadTopAt(x: Float) = when {
        abs(x) < GroundModel.EXIT_HALF_WIDTH -> Belt.BOTTOM
        hasTruck && x > 0 -> GroundModel.TRUCK_BAY_TOP
        else -> Layout.ROAD_TOP
    }

    private fun steps(step: Float, draw: (Float) -> Unit) {
        var distance = 0f
        while (distance < GroundModel.QUEUE_LENGTH) { draw(distance); distance += step }
    }

    private fun MeshBuilder.acrossBelt(from: Int, to: Int) = alongBelt(from, to, -Belt.HALF_WIDTH, Belt.HALF_WIDTH)

    private fun MeshBuilder.alongBelt(from: Int, to: Int, inner: Float, outer: Float) =
        quad(belt.edge(from, inner), belt.edge(from, outer), belt.edge(to, outer), belt.edge(to, inner))

    private fun MeshBuilder.onQueue(side: Int, from: Float, to: Float, left: Float, right: Float) = quad(
        belt.queueEdge(side, from, left), belt.queueEdge(side, from, right),
        belt.queueEdge(side, to, right), belt.queueEdge(side, to, left)
    )

    private fun MeshBuilder.quad(a: Vec, b: Vec, c: Vec, d: Vec) = flat(0f, a.x, a.z, b.x, b.z, c.x, c.z, d.x, d.z)

    private companion object {
        /** Nửa bề ngang phần đường có họa tiết, đủ rộng cho máy tính bảng. */
        const val ROAD_END = 40f
        const val JOINT = 0.07f
        const val SLAB_ROWS = 6
        const val SLAB_WIDTH = 4.2f
        const val SLAB_LENGTH = 2.2f
        const val PLANK = 0.8f
        const val ROAD_PLANK = 1.6f
        const val QUEUE_STEP = 0.8f

        // Tính bằng mẫu của băng, đều là ước của Belt.SAMPLES để khép kín vòng
        const val BELT_STEP = 6
        const val BELT_SLAB = 24
        const val BELT_PLANK = 10

        const val PETAL_SEED = 3
        const val PETAL_COUNT = 70
        const val PETAL_SPREAD = 17f
        const val PETAL_LENGTH = 0.32f

        /** Hai cặp vệt bánh xe, sát mép dưới và mép trên của đường để không chạy dưới ô bến. */
        val TRACKS = floatArrayOf(-19.4f, -17.7f, -7.6f, -5.7f)
    }
}
