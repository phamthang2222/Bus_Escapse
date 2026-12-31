package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.BusHull
import com.phamthang.base.engine.model.design.BusMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Hai skin cùng dáng xe, khác hình vẽ trên nóc: Cherry Bloom và Royal Express. [stripe] là màu sọc bên hông. */
internal class LiveryBus private constructor(folder: String, private val stripe: String) :
    StandardSkin(folder, 134f, 113.5f, 172.6f, 237f, 180f) {

    override fun shape(size: BusSize) = DesignShape.livery(size)

    override fun build(mesh: MeshBuilder, size: BusSize) = LiveryBusMesh(mesh, shape(size), LiveryPlan.of(size), stripe).build()

    companion object {
        val CherryBloom = LiveryBus("cherry_bloom", "FFF4E6")
        val RoyalExpress = LiveryBus("royal_express", "FFDE38")
    }
}

/**
 * Chỗ khác nhau giữa bốn cỡ xe. [nose], [hood], [glass], [mirror] tính từ mép khung phía mũi: mũi xe, hết nắp máy,
 * hết kính trước, gương; [rear], [trunk], [roof], [axles] tính từ mép phía đuôi: đuôi xe, hết cốp, bắt đầu nóc, trục sau.
 */
private class LiveryPlan(
    val nose: Float, val hood: Float, val glass: Float, val mirror: Float,
    val rear: Float, val trunk: Float, val roof: Float, val axles: FloatArray, val windows: Int
) {
    companion object {
        fun of(size: BusSize) = when (size) {
            BusSize.MINI -> LiveryPlan(9f, 50f, 105f, 87f, 14f, 36f, 55f, floatArrayOf(56.5f), 2)
            BusSize.SMALL -> LiveryPlan(9f, 37f, 85f, 67f, 9f, 25f, 44f, floatArrayOf(56.5f), 3)
            BusSize.BIG -> LiveryPlan(9f, 27f, 72f, 52.5f, 9f, 23f, 39f, floatArrayOf(56.5f), 4)
            BusSize.TRUCK -> LiveryPlan(5f, 16f, 59f, 46f, 5f, 12f, 22f, floatArrayOf(49.5f, 95f), 7)
        }
    }
}

private class LiveryBusMesh(mesh: MeshBuilder, shape: DesignShape, private val plan: LiveryPlan, private val stripe: String) :
    BusMesh(mesh, shape, hullOf(shape, plan)) {

    private val isWide = plan.windows == 7

    fun build() {
        shell()
        mesh.solid(NAVY)
        patch(-0.6f, 0.6f, plan.hood, plan.glass, 0.8f, 14, 8)
        mesh.limb(MeshBuilder.BARE)
        patch(-0.5f, 0.5f, tail(plan.roof), tail(plan.trunk), 1f, 12, 4)
        mesh.limb(0)
        for (side in SIDES) {
            if (!isWide) sideWindows(side, 0.37f, 0.54f, plan.glass + 4f, tail(plan.roof + 6f), plan.windows)
            trim(side)
            tyre(side, if (isWide) 59f else 63.5f, 22f, 54f, 79f)
            for (axle in plan.axles) tyre(side, tail(axle), 22f, 54f, 79f)
            mirror(side)
            mesh.solid(LAMP)
            ball(side * 40f, 66f, plan.nose + 9f, 12f, 10f, 9f, 5, 10)
            mesh.solid(RED)
            ball(side * 41f, 66f, tail(plan.rear + 7f), 9f, 10f, 6f, 5, 10)
        }
        mesh.solid(DARK)
        block(plan.nose + 3f, tail(plan.rear + 3f), 20f, 34f, 54f, 6f)
        block(plan.nose - 2f, plan.nose + 6f, 40f, 60f, 22f, 3f)
        if (plan.windows == 2) spoiler()
    }

    private fun trim(side: Int) {
        mesh.limb(MeshBuilder.BARE).solid(stripe)
        patch(side * 0.79f, side * 0.815f, plan.glass, tail(plan.trunk + 6f), 0.6f, 1, 8)
        mesh.solid(STEEL)
        patch(side * 0.92f, side * 0.98f, plan.nose + 6f, tail(plan.rear + 6f), 1.2f, 1, 8)
        mesh.limb(0)
    }

    private fun mirror(side: Int) {
        mesh.solid(DARK)
        box(side * 68f, 90f, plan.mirror, 22f, 5f, 9f, 2f)
        mesh.solid(NAVY)
        box(side * 78f, 90f, plan.mirror, 15f, 18f, 20f, 5f)
    }

    /** Cánh gió ở đuôi xe 4 chỗ. */
    private fun spoiler() {
        mesh.solid(DARK)
        for (side in SIDES) box(side * 30f, 84f, tail(13f), 5f, 26f, 6f, 1.5f)
        mesh.paint(1f)
        block(tail(16f), tail(4f), 94f, 101f, 54f, 3f)
        mesh.solid(DARK)
        for (side in SIDES) box(side * 53.5f, 97f, tail(11f), 10f, 14f, 15f, 3f)
    }

    private companion object {
        fun hullOf(shape: DesignShape, plan: LiveryPlan): BusHull {
            val hood = plan.hood - plan.nose
            val glass = plan.glass - plan.nose
            val trunk = plan.trunk - plan.rear
            val roof = plan.roof - plan.rear
            // Xe 30 chỗ có dãy cửa sổ thấy được từ trên nên hông thoải hơn
            val isWide = plan.windows == 7
            return BusHull(
                nose = plan.nose, rear = shape.tail(plan.rear), roof = 134f, belt = 54f,
                sideWidth = if (isWide) floatArrayOf(0f, 0f, .25f, 53f, .333f, 59f, .417f, 64f, .5f, 69f, .583f, 74f, .667f, 78f, .75f, 80f, 1f, 77f)
                else floatArrayOf(0f, 0f, .25f, 54f, .333f, 61f, .417f, 63f, .5f, 65f, .583f, 67f, .667f, 73f, .75f, 74f, 1f, 72f),
                sideHeight = if (isWide) floatArrayOf(0f, 134f, .25f, 133f, .333f, 128f, .417f, 120f, .5f, 112f, .583f, 104f, .667f, 97f, .75f, 86f, 1f, 20f)
                else floatArrayOf(0f, 134f, .25f, 133f, .333f, 128f, .417f, 112f, .5f, 95f, .583f, 80f, .667f, 72f, .75f, 64f, 1f, 20f),
                frontSlope = floatArrayOf(0f, 58f, 4f, 66f, hood, 74f, glass, 129f, glass + 6f, 134f),
                backSlope = floatArrayOf(0f, 58f, 4f, 68f, trunk, 76f, roof, 129f, roof + 6f, 134f),
                frontRound = 44f, backRound = 40f, frontEnd = plan.glass + 6f, backStart = shape.tail(plan.roof + 6f)
            )
        }
    }
}
