package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.BusHull
import com.phamthang.base.engine.model.design.BusMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin City Bus: xe buýt thành phố có dàn lạnh và dãy đèn trên nóc. */
internal object CityBus : StandardSkin("city_bus", 138f, 119f, 142f, 181f, 142f) {
    override fun build(mesh: MeshBuilder, size: BusSize) {
        val shape = shape(size)
        CityBusMesh(mesh, shape, if (size == BusSize.TRUCK) floatArrayOf(59.5f, 108f) else floatArrayOf(59.5f)).build()
    }
}

/** [rearAxles] tính từ mép khung phía đuôi. */
private class CityBusMesh(mesh: MeshBuilder, shape: DesignShape, private val rearAxles: FloatArray) :
    BusMesh(mesh, shape, hullOf(shape)) {

    fun build() {
        shell()
        mesh.solid(NAVY)
        patch(-0.6f, 0.6f, NOSE + 11f, 67f, 0.8f, 14, 8)
        mesh.limb(MeshBuilder.BARE)
        patch(-0.5f, 0.5f, tail(29f), tail(16f), 1.2f, 12, 4)
        mesh.limb(0)
        for (side in SIDES) {
            trim(side)
            tyre(side, 62.5f, 22f, 50f, 78f)
            for (axle in rearAxles) tyre(side, tail(axle), 22f, 50f, 78f)
            mirror(side)
            mesh.solid(LAMP)
            ball(side * 39.5f, 66f, 17f, 10f, 10f, 8f, 5, 10)
            mesh.solid(RED)
            box(side * 40.5f, 62f, tail(12.5f), 25f, 14f, 8f, 3f)
        }
        roof()
        mesh.solid(DARK)
        block(NOSE - 3f, tail(7f), 20f, 34f, 52f, 6f)
        block(3f, 12f, 40f, 58f, 19f, 3f)
    }

    /** Sọc và cản dưới hai bên hông. */
    private fun trim(side: Int) {
        mesh.limb(MeshBuilder.BARE).solid("8D310F")
        patch(side * 0.79f, side * 0.81f, 74f, tail(30f), 0.6f, 1, 8)
        mesh.solid(CREAM)
        patch(side * 0.84f, side * 0.865f, 74f, tail(30f), 0.6f, 1, 8)
        mesh.solid(STEEL)
        patch(side * 0.92f, side * 0.98f, NOSE + 6f, tail(16f), 1.2f, 1, 8)
        mesh.limb(0)
    }

    private fun mirror(side: Int) {
        mesh.solid(DARK)
        box(side * 64f, 92f, 57f, 26f, 5f, 8f, 2f)
        mesh.solid(NAVY)
        box(side * 77f, 90f, 56.5f, 14f, 20f, 30f, 5f)
    }

    private fun roof() {
        mesh.solid(CREAM)
        block(tail(88f), tail(41f), 132f, 139f, 31f, 4f)
        mesh.solid(DARK)
        block(76f, 89f, 132f, 138f, 32f, 3f)
    }

    private companion object {
        const val NOSE = 10f

        fun hullOf(shape: DesignShape) = BusHull(
            nose = NOSE, rear = shape.tail(10f), roof = 134f, belt = 54f,
            sideWidth = floatArrayOf(0f, 0f, .25f, 40f, .333f, 46f, .417f, 53f, .5f, 60f, .583f, 67f, .667f, 72.5f, .75f, 73.5f, 1f, 72f),
            sideHeight = floatArrayOf(0f, 134f, .25f, 133f, .333f, 128f, .417f, 117f, .5f, 106f, .583f, 95f, .667f, 86f, .75f, 76f, 1f, 20f),
            frontSlope = floatArrayOf(0f, 58f, 4f, 66f, 11f, 76f, 57f, 130f, 62f, 134f),
            backSlope = floatArrayOf(0f, 58f, 4f, 72f, 8f, 80f, 19f, 129f, 26f, 134f),
            frontRound = 40f, backRound = 36f, frontEnd = 74f
        )
    }
}
