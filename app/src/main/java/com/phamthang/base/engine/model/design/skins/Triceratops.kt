package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.BusHull
import com.phamthang.base.engine.model.design.BusMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Triceratops: xe buýt khủng long ba sừng, có diềm cổ và đuôi gai. */
internal object Triceratops : StandardSkin("triceratops", 130f, 69.8f, 93.6f, 134f, 94f) {
    override fun build(mesh: MeshBuilder, size: BusSize) {
        val rear = if (size == BusSize.TRUCK) floatArrayOf(85.5f, 134f) else floatArrayOf(85.5f)
        TriceratopsMesh(mesh, shape(size), rear).build()
    }
}

private class TriceratopsMesh(mesh: MeshBuilder, shape: DesignShape, private val rearAxles: FloatArray) :
    BusMesh(mesh, shape, hullOf(shape)) {

    fun build() {
        shell()
        mesh.solid(NAVY).limb(MeshBuilder.BARE)
        patch(-0.6f, 0.6f, NOSE + 2f, NOSE + 26f, 1f, 12, 4)
        patch(-0.5f, 0.5f, tail(77f), tail(62f), 1.2f, 12, 4)
        mesh.limb(0)
        for (side in SIDES) {
            mesh.limb(MeshBuilder.BARE).solid(GOLD)
            patch(side * 0.8f, side * 0.84f, 74f, tail(66f), 0.6f, 1, 8)
            mesh.solid(STEEL)
            patch(side * 0.9f, side * 0.97f, NOSE + 4f, tail(62f), 1.2f, 1, 8)
            mesh.limb(0)
            tyre(side, 53.5f, 22f, 42f, 69f)
            for (axle in rearAxles) tyre(side, tail(axle), 22f, 42f, 69f)
            // Bàn chân
            mesh.paint(1.03f)
            ball(side * 57.5f, 44f, 53.5f, 19f, 17f, 25f, 6, 12)
            ball(side * 55.5f, 44f, tail(90f), 18f, 17f, 25f, 6, 12)
            mesh.solid(LAMP)
            ball(side * 19f, 58f, 16f, 11f, 11f, 10f, 5, 10)
            horn(side)
        }
        head()
        tailSpikes()
        mesh.solid(DARK)
        block(NOSE + 4f, tail(63f), 18f, 30f, 44f, 6f)
    }

    private fun head() {
        mesh.solid("FFB61E")
        for ((across, along) in listOf(0f to 131f, 28f to 124f, 48f to 104f, 57f to 82f)) for (side in SIDES) {
            if (across == 0f && side < 0) continue
            ball(side * across, 112f - across * 0.2f, along, 21f, 18f, 23f, 6, 12)
        }
        mesh.paint(1.03f)
        ball(0f, 110f, 87f, 53f, 31f, 54f, 10, 22)
        ball(0f, 104f, 47f, 36f, 26f, 40f, 8, 18)
        mesh.solid(CREAM)
        tube(listOf(at(0f, 124f, 66f), at(0f, 135f, 50f), at(0f, 150f, 29f)), 8, 4) { 10f - 9f * it }
    }

    private fun horn(side: Int) {
        mesh.solid(CREAM)
        tube(
            listOf(at(side * 36f, 126f, 106f), at(side * 46f, 138f, 86f), at(side * 56f, 151f, 64f), at(side * 62f, 160f, 43f)), 8, 5
        ) { 12f - 11f * it }
    }

    /** Đuôi vươn ra sau, chếch sang trái như trong hình nhìn từ trên. */
    private fun tailSpikes() {
        mesh.paint(1f)
        tube(
            listOf(at(4f, 58f, tail(76f)), at(0f, 62f, tail(56f)), at(-16f, 68f, tail(34f)), at(-34f, 76f, tail(18f)), at(-51f, 86f, tail(6f))),
            12, 8
        ) { 31f - 30f * it }
        mesh.solid("FFB61E")
        for (x in floatArrayOf(38f, 57f, 74f)) {
            tube(listOf(at(-28f, 78f, tail(x)), at(-38f, 88f, tail(x - 2f)), at(-51f, 100f, tail(x - 6f))), 6, 2) { 9f - 8f * it }
        }
    }

    private companion object {
        const val NOSE = 14f

        fun hullOf(shape: DesignShape) = BusHull(
            nose = NOSE, rear = shape.tail(59f), roof = 126f, belt = 54f,
            sideWidth = floatArrayOf(0f, 0f, .25f, 34f, .333f, 39f, .417f, 43f, .5f, 48f, .583f, 53f, .667f, 56f, .75f, 56.5f, 1f, 54f),
            sideHeight = floatArrayOf(0f, 126f, .25f, 124f, .333f, 119f, .417f, 112f, .5f, 104f, .583f, 95f, .667f, 86f, .75f, 74f, 1f, 20f),
            frontSlope = floatArrayOf(0f, 54f, 6f, 66f, 26f, 100f, 40f, 122f, 48f, 126f),
            backSlope = floatArrayOf(0f, 56f, 6f, 84f, 14f, 112f, 22f, 122f, 28f, 126f),
            frontRound = 40f, backRound = 36f
        )
    }
}
