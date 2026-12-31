package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.Section
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Bullet Train: đầu tàu cao tốc mũi nhọn. */
internal object BulletTrain : StandardSkin("bullet_train", 122f, 70f, 91f, 128f, 92f) {
    override fun build(mesh: MeshBuilder, size: BusSize) = BulletTrainMesh(mesh, shape(size)).build()
}

private class BulletTrainMesh(mesh: MeshBuilder, shape: DesignShape) : DesignMesh(mesh, shape) {

    fun build() {
        val rear = tail(15f)
        mesh.solid(DARK)
        block(70f, rear - 6f, 8f, 26f, 46f, 4f)
        block(rear - 6f, tail(4f), 24f, 84f, 31f, 4f)
        mesh.solid(STEEL)
        for (x in floatArrayOf(6.5f, 13f)) block(tail(x + 2f), tail(x - 2f), 20f, 88f, 33f, 1.5f)
        for (side in SIDES) for (s in floatArrayOf(92f, 118f, rear - 66f, rear - 34f)) tyre(side, s, 13f, 40f, 54f) { mesh.solid(SILVER) }
        mesh.paint(1f)
        loft(
            Section(4f, 6f, 26f, 40f), Section(12f, 15f, 22f, 48f), Section(26f, 26f, 18f, 58f), Section(52f, 39f, 16f, 76f), Section(88f, 50.5f, 16f, 100f),
            Section(132f, 57f, 16f, 117f), Section(158f, 57.5f, 16f, 122f), Section(rear - 12f, 57.5f, 16f, 122f), Section(rear, 52f, 20f, 117f),
            square = 3.6f, smooth = 2
        )
        mesh.limb(MeshBuilder.BARE)
        for (side in SIDES) {
            val from = 132f
            val length = rear - 14f - from
            mesh.paint(0.55f, 0.6f, 0.75f)
            box(side * 56f, 48f, from + length / 2, 4f, 9f, length, 1.5f)
            mesh.solid(NAVY)
            box(side * 56f, 74f, rear - 34f, 4f, 48f, 22f, 2f)
            box(side * 55.3f, 84f, from + (length - 48f) / 2, 4f, 18f, length - 54f, 2f)
        }
        mesh.limb(0)
    }
}
