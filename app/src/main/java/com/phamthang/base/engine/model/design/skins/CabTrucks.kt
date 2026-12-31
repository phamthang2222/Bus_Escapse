package com.phamthang.base.engine.model.design.skins

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.model.design.DesignMesh
import com.phamthang.base.engine.model.design.DesignShape
import com.phamthang.base.engine.model.design.Section
import com.phamthang.base.engine.model.design.StandardSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Skin Fire Rescue: xe cứu hỏa có thang và cuộn vòi trên nóc. */
internal object FireRescue : StandardSkin("fire_rescue", 118f, 154f, 203f, 284f, 206f) {
    override fun build(mesh: MeshBuilder, size: BusSize) {
        val rear = if (size == BusSize.TRUCK) floatArrayOf(68.5f, 117f) else floatArrayOf(68.5f)
        FireRescueMesh(mesh, shape(size), rear).build()
    }
}

/** Skin Cargo Truck: xe tải thùng gân. */
internal object CargoTruck : StandardSkin("cargo_truck", 144f, 68f, 90f, 128f, 91f) {
    override fun build(mesh: MeshBuilder, size: BusSize) {
        val rear = if (size == BusSize.TRUCK) floatArrayOf(49.5f, 98f) else floatArrayOf(49.5f)
        CargoTruckMesh(mesh, shape(size), rear).build()
    }
}

/** Phần chung của xe có cabin rời thùng. */
private abstract class CabTruckMesh(mesh: MeshBuilder, shape: DesignShape) : DesignMesh(mesh, shape) {

    /** Cabin từ mũi [s0] tới lưng [s1]; kính trước nghiêng từ [glassFrom] lên tới nóc ở [glassTo]. */
    protected fun cab(s0: Float, glassFrom: Float, glassTo: Float, s1: Float, half: Float, roof: Float) {
        mesh.paint(1f)
        block(s0, s1, 26f, 72f, half, 9f, 2)
        loft(
            Section(s0 + 2f, half - 6f, 60f, 72f), Section(glassFrom, half - 2f, 60f, 80f), Section(glassTo, half - 3f, 60f, roof),
            Section(s1, half - 3f, 60f, roof), square = 7f, smooth = 2
        )
        mesh.limb(MeshBuilder.BARE).solid(NAVY)
        for (side in SIDES) box(side * (half - 3f), 90f, (glassTo + s1) / 2 - 6f, 4f, 30f, (s1 - glassTo) * 0.7f, 3f)
        mesh.limb(0)
    }

    protected fun lamps(side: Int, across: Float, along: Float) {
        mesh.solid(LAMP)
        ball(side * across, 66f, along, 11f, 10f, 8f, 5, 10)
    }

    protected fun mirror(side: Int, across: Float, along: Float) {
        mesh.solid(DARK)
        box(side * (across - 9f), 88f, along, 14f, 5f, 8f, 2f)
        mesh.solid(NAVY)
        box(side * across, 88f, along, 12f, 20f, 23f, 4f)
    }
}

private class FireRescueMesh(mesh: MeshBuilder, shape: DesignShape, private val rearAxles: FloatArray) : CabTruckMesh(mesh, shape) {

    fun build() {
        mesh.solid(DARK)
        block(10f, tail(7f), 20f, 38f, 60f, 4f)
        mesh.paint(1f)
        block(90f, tail(11f), 30f, 112f, 67f, 7f, 2)
        cab(13f, 21f, 64f, 103f, 72f, 114f)
        for (side in SIDES) {
            lamps(side, 47f, 18f)
            mirror(side, 77f, 41f)
            tyre(side, 53.5f, 22f, 52f, 78f)
            for (axle in rearAxles) tyre(side, tail(axle), 22f, 48f, 78f)
            panels(side)
            siren(side)
        }
        mesh.solid(STEEL)
        block(3f, 14f, 24f, 44f, 50f, 4f)
        ladder()
    }

    /** Cửa cuốn, sọc trắng, cuộn vòi bên hông và bậc thép ở mép nóc. */
    private fun panels(side: Int) {
        val rear = tail(68.5f)
        mesh.limb(MeshBuilder.BARE).solid("FFF9DC")
        box(side * 67f, 48f, (100f + tail(14f)) / 2, 3f, 6f, tail(14f) - 100f, 1f)
        mesh.solid(NAVY)
        val from = 112f
        val to = tail(104f)
        box(side * 67f, 78f, (from + to) / 2, 3f, 36f, to - from, 1f)
        mesh.solid(STEEL)
        for (i in 0..3) box(side * 67.8f, 66f + i * 8f, (from + to) / 2, 3f, 3f, to - from - 6f, 1f)
        fun disc(radius: Float, extra: Float) =
            at(side * 67f, 80f, rear).let { mesh.wheel(it.x, it.y, it.z, radius * shape.unit, extra * shape.unit, 14) }
        mesh.solid(SILVER)
        disc(20f, 3f)
        mesh.solid(RED)
        disc(12f, 4f)
        mesh.limb(0).solid(STEEL)
        for (x in floatArrayOf(41f, 68f, 95f, 123f)) box(side * 62f, 111f, tail(x), 13f, 6f, 20f, 2f)
    }

    private fun siren(side: Int) {
        mesh.solid(DARK)
        box(side * 56f, 114f, 94f, 22f, 12f, 46f, 3f)
        mesh.solid("16A4FF")
        box(side * 56f, 121f, 104f, 16f, 10f, 20f, 3f)
        mesh.solid(RED)
        box(side * 56f, 121f, 83.5f, 16f, 10f, 17f, 3f)
    }

    /**
     * Thang gồm hai thành và các bậc, kê trên bệ tối; cuộn vòi nằm dưới đuôi thang. Mũi tên vắt từ thang sang cabin
     * nên các phần này phải cao gần bằng nhau, nếu không mũi tên bị đứt đoạn.
     */
    private fun ladder() {
        val from = 135f
        val to = tail(21f)
        mesh.solid(DARK)
        block(from, tail(16f), 106f, 113f, 41f, 3f)
        mesh.solid(GOLD)
        ball(0f, 107f, tail(50f), 38f, 9f, 40f, 4, 16)
        mesh.solid(STEEL)
        for (side in SIDES) box(side * 37.5f, 113f, (from + to) / 2, 6f, 8f, to - from, 2f)
        mesh.solid(CREAM)
        for (side in SIDES) box(side * 27.5f, 114f, (from + to) / 2, 11f, 9f, to - from, 3f)
        mesh.solid(SILVER)
        val rungs = ((to - from) / 40f).toInt()
        for (i in 0..rungs) box(0f, 114f, tail(41f) - i * (tail(41f) - from - 10f) / rungs, 48f, 6f, 8f, 1.5f)
    }
}

private class CargoTruckMesh(mesh: MeshBuilder, shape: DesignShape, private val rearAxles: FloatArray) : CabTruckMesh(mesh, shape) {

    fun build() {
        mesh.solid(DARK)
        block(8f, tail(14f), 20f, 40f, 48f, 4f)
        mesh.solid(STEEL)
        block(90f, 118f, 34f, 70f, 61f, 4f)
        cab(7f, 20f, 62f, 95f, 55.5f, 116f)
        mesh.paint(1.05f)
        block(55f, 95f, 112f, 122f, 44f, 5f, 2)
        val front = 105f
        val rear = tail(5f)
        mesh.paint(1f)
        block(front, rear, 36f, 142f, 67f, 6f, 2)
        for (side in SIDES) {
            sides(side, front, rear)
            lamps(side, 41f, 14f)
            mirror(side, 67f, 51f)
            tyre(side, 53.5f, 22f, 48f, 76f)
            for (axle in rearAxles) tyre(side, tail(axle), 22f, 48f, 76f)
            mesh.solid(STEEL)
            box(side * 28f, 90f, tail(8f), 40f, 60f, 8f, 3f)
            mesh.solid(RED)
            box(side * 54f, 52f, tail(4f), 16f, 10f, 5f, 2f)
        }
        mesh.solid(DARK)
        block(4f, 12f, 36f, 58f, 31f, 3f)
    }

    /** Gân thùng và nẹp trắng. */
    private fun sides(side: Int, front: Float, rear: Float) {
        val ribs = ((rear - front) / 27f).toInt()
        mesh.limb(MeshBuilder.BARE).paint(0.82f)
        for (i in 0 until ribs) box(side * 66.6f, 92f, front + 14f + i * (rear - front - 28f) / (ribs - 1), 3f, 78f, 8f, 1f)
        mesh.solid("E4F6FF")
        box(side * 66.6f, 46f, (front + rear) / 2, 3.4f, 7f, rear - front - 10f, 1f)
        mesh.limb(0)
    }
}
