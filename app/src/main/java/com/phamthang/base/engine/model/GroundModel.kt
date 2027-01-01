package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.dist
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Mặt đất: nền, băng chuyền, đường chờ và đường xe chạy, vẽ theo hình [belt] và màu của [theme]. */
internal class GroundModel(private val belt: Belt, private val hasTruck: Boolean, private val theme: MapTheme) {
    /**
     * Góc bo giữa băng và một mép đường khác: cung tròn tâm [center] từ góc [from] (chạm băng) tới góc [to].
     * Phần cần tô là hình quạt nhìn từ [inside], mở rộng thêm tới [onBelt] và [onRoad]; cả ba nằm trong lòng đường.
     */
    private class Fillet(
        val inside: Vec, val onBelt: Vec, val onRoad: Vec,
        val center: Vec, val radius: Float, val from: Float, val to: Float
    )

    /** Tim băng, để đo khoảng cách. */
    private val beltLine = List(Belt.SAMPLES) { belt.edge(it, 0f) }
    private val fillets = listOf(-1, 1).map(::roadFillet) +
        listOf(0, 1).flatMap { side -> listOf(false, true).map { queueFillet(side, isUpper = it) } }

    fun build() = MeshBuilder().apply {
        if (theme.backdrop == null) plaza()
        // Viền ngoài, viền trong rồi tới mặt đường, lớp sau đè lên lớp trước
        roads(theme.roadRim, theme.rimWidth)
        roads(theme.roadEdge, theme.edgeWidth)
        roads(theme.road, 0f)
        PavingModel(belt, hasTruck, theme).addTo(this)
        island(theme.roadEdge, -Belt.HALF_WIDTH)
        island(theme.island, -Belt.HALF_WIDTH - theme.edgeWidth)
        solid(theme.laneMark)
        var x = -60f
        while (x < 60f) { rect(x, Layout.ROAD_BOTTOM - 0.95f, x + 1.4f, Layout.ROAD_BOTTOM - 0.65f); x += 3.2f }
    }

    /** Quảng trường lát gạch và bãi đỗ. */
    private fun MeshBuilder.plaza() {
        solid("DDE5F8").rect(-90f, -120f, 90f, Layout.ROAD_TOP)
        solid("CFD9F2")
        var x = -60f
        while (x <= 60f) { rect(x - 0.06f, -100f, x + 0.06f, Layout.ROAD_TOP); x += 3f }
        var z = -99f
        while (z < Layout.ROAD_TOP) { rect(-60f, z - 0.06f, 60f, z + 0.06f); z += 3f }
        solid("CDD0E8").rect(-90f, Layout.ROAD_BOTTOM, 90f, 90f)
    }

    /** Mọi phần đường đi bằng một màu, nới ra mỗi bên [grow]. */
    private fun MeshBuilder.roads(color: String, grow: Float) {
        solid(color)
        val inner = -Belt.HALF_WIDTH - 0.1f
        val outer = Belt.HALF_WIDTH + grow
        for (i in 0 until Belt.SAMPLES step BELT_STEP) {
            val next = i + BELT_STEP
            quad(belt.edge(i, inner), belt.edge(i, outer), belt.edge(next, outer), belt.edge(next, inner))
        }
        for (side in 0..1) {
            var from = ON_BELT
            while (from < QUEUE_LENGTH) {
                val to = from + QUEUE_STEP
                quad(belt.queueEdge(side, from, -outer), belt.queueEdge(side, from, outer), belt.queueEdge(side, to, outer), belt.queueEdge(side, to, -outer))
                from = to
            }
        }
        rect(-90f, Layout.ROAD_TOP - grow, 90f, Layout.ROAD_BOTTOM + minOf(grow, theme.edgeWidth))
        if (hasTruck) rect(EXIT_HALF_WIDTH, TRUCK_BAY_TOP - grow, 90f, Layout.ROAD_TOP)
        rect(-EXIT_HALF_WIDTH, Belt.BOTTOM - 1f, EXIT_HALF_WIDTH, Layout.ROAD_TOP)
        for (fillet in fillets) fill(fillet, grow)
    }

    private fun MeshBuilder.fill(fillet: Fillet, grow: Float) = with(fillet) {
        val r = radius - grow
        val arc = List(FILLET_STEPS + 1) {
            val angle = from + (to - from) * it / FILLET_STEPS
            Vec(center.x + cos(angle) * r, center.z + sin(angle) * r)
        }
        (listOf(onBelt) + arc + onRoad).zipWithNext { a, b -> flat(0f, inside.x, inside.z, a.x, a.z, b.x, b.z) }
    }

    /** Bo chỗ băng chuyền giao với mép trên của đường, bên trái ([side] = -1) hoặc phải (1). */
    private fun roadFillet(side: Int): Fillet {
        val top = if (hasTruck && side > 0) TRUCK_BAY_TOP else Layout.ROAD_TOP
        val center = Vec(side * EXIT_HALF_WIDTH, top - ROAD_FILLET)
        while (center.nearest(beltLine).second < Belt.HALF_WIDTH + ROAD_FILLET) center.x += side * 0.02f
        val inside = Vec(0f, Layout.ROAD_TOP)
        return fillet(inside, Vec(0f, Belt.BOTTOM - 1f), inside, center, ROAD_FILLET, Vec(center.x, top))
    }

    /** Bo chỗ đường chờ [side] nối vào băng, ở mép dưới hoặc mép trên của đường chờ. */
    private fun queueFillet(side: Int, isUpper: Boolean): Fillet {
        val radius = if (isUpper) UPPER_QUEUE_FILLET else LOWER_QUEUE_FILLET
        val offset = Belt.HALF_WIDTH + radius
        val entry = ((if (side == 0) belt.leftEntry else belt.rightEntry) / belt.rows * Belt.SAMPLES).toInt()
        // Lăn hình tròn dọc mép ngoài của băng, từ chỗ nối đi ra tới khi vừa chạm đường chờ
        val step = if (isUpper == (side == 1)) 1 else -1
        val queueLine = List(QUEUE_SAMPLES) { belt.queueEdge(side, ON_BELT + it * QUEUE_SAMPLE_STEP, 0f) }
        var center = belt.edge(entry, offset)
        var gap = center.nearest(queueLine).second
        for (i in 1..Belt.SAMPLES / 2) {
            val next = belt.edge((entry + step * i + Belt.SAMPLES) % Belt.SAMPLES, offset)
            val nextGap = next.nearest(queueLine).second
            if (nextGap >= offset) {
                val t = (offset - gap) / (nextGap - gap)
                center = Vec(center.x + (next.x - center.x) * t, center.z + (next.z - center.z) * t)
                break
            }
            center = next
            gap = nextGap
        }
        val inside = belt.edge(entry, 0f)
        val onQueue = center.nearest(queueLine).first
        return fillet(inside, inside, onQueue, center, radius, onQueue)
    }

    /** Điểm gần nhất trên [line] và khoảng cách tới đó. */
    private fun Vec.nearest(line: List<Vec>): Pair<Vec, Float> =
        line.map { it to dist(it.x, it.z, x, z) }.minBy { it.second }

    /** Cung chạm băng ở một đầu, đầu kia chạm mép đường về phía [toward]; đi theo phía ngắn. */
    private fun fillet(inside: Vec, onBelt: Vec, onRoad: Vec, center: Vec, radius: Float, toward: Vec): Fillet {
        val belt = center.nearest(beltLine).first
        val from = atan2(belt.z - center.z, belt.x - center.x)
        var sweep = atan2(toward.z - center.z, toward.x - center.x) - from
        if (sweep > PI) sweep -= 2 * PI.toFloat() else if (sweep < -PI) sweep += 2 * PI.toFloat()
        return Fillet(inside, onBelt, onRoad, center, radius, from, from + sweep)
    }

    /** Khoảng sân ở giữa băng chuyền. */
    private fun MeshBuilder.island(color: String, offset: Float) {
        solid(color)
        val middle = (belt.edge(0, 0f).z + belt.edge(Belt.SAMPLES / 2, 0f).z) / 2
        for (i in 0 until Belt.SAMPLES step BELT_STEP) {
            val a = belt.edge(i, offset)
            val b = belt.edge(i + BELT_STEP, offset)
            flat(0f, 0f, middle, a.x, a.z, b.x, b.z)
        }
    }

    private fun MeshBuilder.quad(a: Vec, b: Vec, c: Vec, d: Vec) = flat(0f, a.x, a.z, b.x, b.z, c.x, c.z, d.x, d.z)

    companion object {
        /** Nửa bề ngang lối đi từ băng chuyền xuống đường. */
        const val EXIT_HALF_WIDTH = 3.4f

        /** Mép trên của hốc chứa đầu Truck, lõm vào quảng trường. */
        const val TRUCK_BAY_TOP = -23.7f
        private const val BELT_STEP = 6
        private const val QUEUE_STEP = 0.8f

        // Các điểm trên tim đường chờ, đủ dài để qua hết khúc cua
        private const val QUEUE_SAMPLES = 240
        private const val QUEUE_SAMPLE_STEP = 0.1f

        /** Phần đường chờ đủ dài để ra khỏi mép trên màn hình. */
        const val QUEUE_LENGTH = 40f

        /** Đường chờ bắt đầu ở ngoài băng; lùi lại chừng này thì tới tim băng. */
        private const val ON_BELT = -4f

        // Bán kính bo; mép trên của đường chờ nằm phía trong khúc cua nên bo nhỏ hơn
        private const val ROAD_FILLET = 3f
        private const val LOWER_QUEUE_FILLET = 5f
        private const val UPPER_QUEUE_FILLET = 2.5f
        private const val FILLET_STEPS = 16
    }
}
