package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.Exhaust
import com.phamthang.base.engine.model.design.Corner
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.Section
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Steam Engine: đầu máy hơi nước, cabin ở sau, ống khói và tấm gạt phía trước. */
internal object SteamEngine : StandardSkin("steam_engine", 128f, 107f, 127f, 161f, 127f) {

    /** Khói bay ra từ ống khói. */
    override val exhaust = Exhaust(across = 0.3f, forward = 3.45f, height = 4.7f)

    override fun build(mesh: MeshBuilder, size: BusSize) {
        val shape = shape(size)
        val wheels = when (size) {
            BusSize.MINI -> 4
            BusSize.SMALL -> 5
            BusSize.BIG -> 6
            BusSize.TRUCK -> 7
        }
        SteamEngineMesh(mesh, shape, wheels).build()
    }
}

private class SteamEngineMesh(mesh: MeshBuilder, shape: DesignShape, private val wheels: Int) : DesignMesh(mesh, shape) {

    fun build() {
        val length = shape.artLength
        mesh.solid(DARK)
        block(22f, tail(21f), 26f, 46f, 55f, 3f)
        mesh.solid(RED)
        for (side in SIDES) box(side * 58f, 46f, length / 2, 14f, 7f, length - 46f, 2f)
        for (side in SIDES) {
            for (i in 0 until wheels) {
                tyre(side, tail(46f + (length - 92f) * i / (wheels - 1)), 21f, 46f, 70f) { mesh.solid(RED) }
            }
            mesh.limb(MeshBuilder.BARE).solid(SILVER)
            box(side * 72f, 21f, length / 2, 4f, 5f, length - 90f, 1.5f)
            mesh.limb(0)
        }
        boiler()
        chimney()
        cab()
        cowcatcher()
    }

    private fun boiler() {
        mesh.paint(1f)
        loft(
            Section(33f, 40f, 24f, 98f), Section(40f, 47f, 18f, 106f), Section(tail(90f), 47f, 18f, 106f), Section(tail(71f), 47f, 18f, 106f),
            square = 2.5f, smooth = 2
        )
        mesh.solid(GOLD)
        for (s in floatArrayOf(47.5f, tail(98f))) loft(Section(s - 5.5f, 49f, 16f, 108f), Section(s + 5.5f, 49f, 16f, 108f), square = 2.5f, smooth = 1)
        for (side in SIDES) {
            mesh.solid(LAMP)
            ball(side * 41f, 64f, 31f, 11f, 11f, 9f, 5, 10)
        }
        mesh.solid(STEEL)
        barrel(0f, 60f, 27f, 36f, 34f)
        mesh.solid(GOLD)
        barrel(0f, 60f, 24f, 30f, 12f)
    }

    /** Ống khói và cabin thấp hơn hình chiếu bên: cao quá thì che mất mũi tên khi camera nhìn nghiêng. */
    private fun chimney() {
        mesh.solid(DARK)
        column(0f, 81f, 96f, 112f, 25f)
        mesh.solid(GOLD)
        column(0f, 81f, 110f, 121f, 37f, 24)
    }

    private fun cab() {
        mesh.paint(1f)
        block(tail(92f), tail(11f), 40f, 120f, 62f, 5f, 2)
        mesh.limb(MeshBuilder.BARE).solid(NAVY)
        for (side in SIDES) box(side * 61.5f, 96f, tail(51f), 4f, 36f, 54f, 3f)
        block(tail(90f), tail(9f), 80f, 112f, 46f, 3f)
        mesh.solid(GOLD)
        for (side in SIDES) box(side * 62.5f, 96f, tail(51f), 4f, 36f, 6f, 1.5f)
        mesh.limb(0)
        mesh.paint(1.05f)
        block(tail(97f), tail(6f), 118f, 128f, 70f, 5f, 2)
    }

    private fun cowcatcher() {
        mesh.solid(RED)
        slab(10f, Corner(-66f, 36f, 52f), Corner(-33f, 7f, 20f), Corner(33f, 7f, 20f), Corner(66f, 36f, 52f))
    }
}
