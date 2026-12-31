package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.Exhaust
import com.phamthang.base.engine.model.design.Corner
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.Section
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Orbit Rocket: tàu vũ trụ có cánh tam giác, buồng lái kính tròn và ba động cơ. */
internal object OrbitRocket : StandardSkin("orbit_rocket", 104f, 91f, 111f, 145f, 111f) {
    override val exhaust = Exhaust(across = 1.75f, forward = -6.2f, height = 1.6f)

    override fun build(mesh: MeshBuilder, size: BusSize) = OrbitRocketMesh(mesh, shape(size)).build()
}

private class OrbitRocketMesh(mesh: MeshBuilder, shape: DesignShape) : DesignMesh(mesh, shape) {

    fun build() {
        engines()
        for (side in SIDES) {
            tyre(side, 89.5f, 20f, 40f, 60f)
            tyre(side, tail(81.5f), 20f, 40f, 60f)
            mesh.paint(0.98f)
            slab(
                34f, Corner(side * 28f, tail(42f), 58f), Corner(side * 76f, tail(57f), 50f), Corner(side * 82f, tail(64f), 49f),
                Corner(side * 79f, tail(82f), 49f), Corner(side * 44f, 96f, 56f), Corner(side * 28f, 96f, 58f)
            )
        }
        mesh.paint(1.02f)
        val rear = tail(37f)
        loft(
            Section(2f, 1f, 50f, 54f), Section(18f, 14f, 38f, 68f), Section(40f, 27f, 26f, 82f), Section(68f, 38f, 18f, 96f),
            Section(100f, 44.5f, 14f, 104f), Section(rear - 40f, 45f, 14f, 104f), Section(rear - 12f, 38f, 20f, 98f), Section(rear, 26f, 32f, 86f),
            square = 2.4f
        )
        mesh.solid(STEEL)
        ball(0f, 98f, 87.5f, 41.5f, 15f, 41.5f, 6, 20)
        mesh.solid("1FA8FF")
        ball(0f, 100f, 88f, 35f, 25f, 35f, 8, 20)
        mesh.solid(STEEL)
        block(tail(63f), tail(48f), 60f, 107f, 34f, 6f, 2)
    }

    private fun engines() {
        mesh.solid(STEEL)
        barrel(0f, 58f, tail(60f), tail(20f), 24f)
        for (side in SIDES) barrel(side * 47.5f, 44f, tail(90f), tail(26f), 14.5f)
        mesh.solid(GOLD)
        for (side in SIDES) barrel(side * 47.5f, 44f, tail(41f), tail(14f), 12f)
        mesh.solid("1FA8FF")
        barrel(0f, 58f, tail(38f), tail(7f), 18.5f)
        for (side in SIDES) barrel(side * 47.5f, 44f, tail(19f), tail(9f), 8.5f)
        mesh.solid(CREAM)
        barrel(0f, 58f, tail(22f), tail(4f), 11.5f)
    }
}
