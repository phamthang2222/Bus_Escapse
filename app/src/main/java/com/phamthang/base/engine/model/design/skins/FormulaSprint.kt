package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.Exhaust
import com.phamthang.base.engine.model.design.Corner
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.Section
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Formula Sprint: xe đua công thức một bánh hở, có tay đua đội mũ. */
internal object FormulaSprint : StandardSkin("formula_sprint", 88f, 66f, 88f, 125f, 88f) {
    override val exhaust = Exhaust(across = 0.7f, forward = -5.9f, height = 1.7f)

    override fun build(mesh: MeshBuilder, size: BusSize) = FormulaSprintMesh(mesh, shape(size)).build()
}

private class FormulaSprintMesh(mesh: MeshBuilder, shape: DesignShape) : DesignMesh(mesh, shape) {

    fun build() {
        body()
        for (side in SIDES) {
            tyre(side, tail(50.5f), 33f, 43f, 84f)
            tyre(side, 63.5f, 27f, 44f, 78f)
            suspension(side)
        }
        wings()
        mesh.solid(DARK)
        ball(0f, 85f, 116f, 32f, 12f, 39f, 6, 20)
        mesh.solid(GOLD)
        ball(0f, 99f, 122f, 20f, 21f, 20f, 8, 14)
    }

    private fun body() {
        val rear = tail(22f)
        // Hộp gió hai bên
        mesh.paint(0.98f)
        slab(
            16f, Corner(-36f, 94f, 50f), Corner(-66f, 124f, 50f),
            Corner(-66f, tail(94f), 50f), Corner(-36f, tail(70f), 50f), Corner(36f, tail(70f), 50f), Corner(66f, tail(94f), 50f),
            Corner(66f, 124f, 50f), Corner(36f, 94f, 50f)
        )
        mesh.paint(1.02f)
        loft(
            Section(4f, 8f, 18f, 28f), Section(30f, 14f, 16f, 40f), Section(76f, 26f, 14f, 62f), Section(112f, 35f, 14f, 80f),
            Section(160f, 36f, 14f, 88f), Section(rear - 30f, 36f, 16f, 86f), Section(rear - 8f, 32f, 20f, 80f), Section(rear, 26f, 26f, 72f),
            square = 3.2f
        )
        mesh.solid(DARK)
        block(tail(51f), tail(26f), 82f, 90f, 12.5f, 3f)
        mesh.solid(SILVER)
        for (side in SIDES) barrel(side * 14f, 42f, tail(26f), tail(14f), 6f)
    }

    private fun suspension(side: Int) {
        mesh.solid(STEEL)
        for ((s0, s1) in listOf(52f to 58f, 84f to 70f, tail(44f) to tail(38f), tail(78f) to tail(58f))) {
            tube(listOf(at(side * 26f, 36f, s0), at(side * 40f, 32f, (s0 + s1) / 2), at(side * 52f, 30f, s1)), 6, 1) { 3.5f }
        }
    }

    private fun wings() {
        mesh.paint(1f)
        block(6f, 30f, 14f, 24f, 68f, 3f)
        block(tail(30f), tail(5f), 108f, 117f, 64f, 3f)
        mesh.solid(DARK)
        for (side in SIDES) {
            box(side * 68f, 24f, 19f, 7f, 22f, 32f, 2.5f)
            box(side * 66f, 106f, tail(21.5f), 8f, 30f, 35f, 2.5f)
            box(side * 16f, 88f, tail(18f), 5f, 44f, 10f, 1.5f)
        }
    }
}
