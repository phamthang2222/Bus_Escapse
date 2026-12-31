package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.Exhaust
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Farm Tractor: máy kéo kéo theo thùng gỗ. */
internal object FarmTractor : StandardSkin("farm_tractor", 104f, 38f, 60f, 98f, 63f) {

    /** Khói bay ra từ ống xả trên nắp máy. */
    override val exhaust = Exhaust(across = 0.8f, forward = 4.2f, height = 5.7f)

    override fun build(mesh: MeshBuilder, size: BusSize) = FarmTractorMesh(mesh, shape(size)).build()
}

private class FarmTractorMesh(mesh: MeshBuilder, shape: DesignShape) : DesignMesh(mesh, shape) {

    fun build() {
        wagon()
        mesh.solid(DARK)
        block(12f, tail(19f), 32f, 46f, 34f, 4f)
        mesh.solid(STEEL)
        block(106f, 177f, 44f, 56f, 21f, 3f)
        mesh.paint(1.05f)
        ball(0f, 56f, 155.5f, 11.5f, 9f, 11.5f, 5, 12)
        tractor()
    }

    private fun wagon() {
        val front = 167f
        val rear = tail(6f)
        val middle = (front + rear) / 2
        mesh.paint(0.9f)
        block(front + 2f, rear - 2f, 46f, 94f, 59f, 4f)
        mesh.paint(1.04f)
        for (side in SIDES) {
            box(side * 56.5f, 80f, middle, 10f, 62f, rear - front, 3f, 2)
            // Rãnh giữa các tấm ván
            mesh.limb(MeshBuilder.BARE).paint(0.62f)
            for (h in floatArrayOf(68f, 88f)) box(side * 61f, h, middle, 2f, 3f, rear - front - 6f, 0.8f)
            mesh.limb(0).solid(STEEL)
            for (s in floatArrayOf(front + 14f, middle, rear - 14f)) box(side * 60f, 82f, s, 6f, 66f, 9f, 2f)
            tyre(side, tail(54.5f), 26f, 44f, 76f)
            mesh.solid(RED)
            box(side * 38f, 60f, tail(6f), 17f, 12f, 7f, 2f)
            mesh.paint(1.04f)
        }
        for (s in floatArrayOf(front + 5f, rear - 5f)) box(0f, 80f, s, 122f, 62f, 10f, 3f, 2)
    }

    private fun tractor() {
        for (side in SIDES) {
            tyre(side, 84f, 40f, 42f, 84f)
            tyre(side, 21.5f, 22f, 30f, 58f)
            mesh.paint(1.06f)
            box(side * 48.5f, 84f, 110.5f, 13f, 10f, 57f, 4f, 2)
            mesh.solid(LAMP)
            ball(side * 34f, 84f, 12f, 11f, 11f, 8f, 5, 10)
        }
        mesh.paint(1f)
        block(82f, 140f, 44f, 80f, 48f, 7f, 2)
        block(8f, 86f, 44f, 100f, 41f, 9f, 2)
        mesh.solid(DARK)
        block(90f, 133f, 74f, 82f, 37f, 5f)
        ball(0f, 96f, 93.5f, 16.5f, 5f, 16.5f, 5, 14)
        mesh.solid(STEEL)
        block(122f, 134f, 76f, 106f, 30f, 4f, 2)
        mesh.solid(DARK)
        block(5f, 12f, 52f, 94f, 31f, 2f)
        mesh.solid(STEEL)
        column(-22.5f, 59f, 98f, 140f, 7f, 12)
        mesh.solid(DARK)
        column(-22.5f, 59f, 138f, 152f, 12f, 14)
    }
}
