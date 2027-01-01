package com.phamthang.base.engine.model

import com.badlogic.gdx.math.Vector3
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Vật trang trí của từng map, nằm gọn trong bán kính [RADIUS] quanh gốc tọa độ. Chỉ để ngắm, không ảnh hưởng luật chơi. */
internal object PropModels {
    const val RADIUS = 3f
    private const val STONE = "B9BDC9"
    private const val SAND = "E9B96B"
    private const val DARK_SAND = "D49F50"

    // region City Park

    fun flowerBed() = MeshBuilder().apply {
        disk("F4ECDA", 0f, 0.5f, 0f, 2.9f, height = 0.5f)
        disk("4FA83A", 0f, 0.56f, 0f, 2.55f)
        val petals = listOf("FF7DB5", "FFD23F", "FFFFFF", "FF7DB5", "FFD23F")
        around(14) { i, c, s ->
            ball("6CC644", c * 2f, 0.75f, s * 2f, 0.5f, 0.35f)
            ball(petals[i % petals.size], c * 2f, 1.1f, s * 2f, 0.32f)
        }
        ball("5BB63F", 0f, 1.3f, 0f, 1.25f)
        ball("7ED152", -0.2f, 2.3f, -0.1f, 0.85f)
        around(5) { _, c, s -> ball("FF7DB5", c * 0.85f, 2.1f, s * 0.85f, 0.26f) }
    }

    fun bench() = MeshBuilder().apply {
        disk("86CC55", 0f, 0.12f, 0f, 3f, 2.8f)
        for (side in SIDES) box("4A5068", side * 1.4f, 0.5f, 0.5f, 0.22f, 1f, 1.3f)
        for (i in 0..2) box("B9743C", 0f, 1f, 0.15f + i * 0.42f, 3.6f, 0.2f, 0.34f)
        for (i in 0..1) box("CE8748", 0f, 1.5f + i * 0.5f, -0.25f, 3.6f, 0.38f, 0.2f)
        for (side in SIDES) {
            ball("4FA83A", side * 1.9f, 0.7f, -1.4f, 0.95f)
            ball("FF7DB5", side * 1.9f, 1.6f, -1.3f, 0.28f)
            ball("FFD23F", side * 1.4f, 1.4f, -1.2f, 0.24f)
        }
        ball("5BB63F", 0f, 0.7f, -1.6f, 1.05f)
    }

    // endregion
    // region Marina

    fun beachUmbrella() = MeshBuilder().apply {
        // Khăn tắm sọc
        box("35B8C9", 1.5f, 0.12f, 1.2f, 1.7f, 0.16f, 3f)
        for (i in -1..1) box("FFFFFF", 1.5f, 0.16f, 1.2f + i * 0.9f, 1.7f, 0.14f, 0.3f)
        disk("8A5A34", -0.5f, 3.4f, -0.6f, 0.12f, height = 3.4f)
        cone(-0.5f, 2.6f, 3.5f, -0.6f, 2.35f, 10, "FF5A4E", "FFFFFF")
        ball("FFD23F", -0.5f, 3.6f, -0.6f, 0.24f)
        // Bóng bơi
        ball("FFFFFF", -1.6f, 0.6f, 2.1f, 0.62f)
        ball("FF5A4E", -1.6f, 0.72f, 2.1f, 0.55f)
    }

    fun sandCastle() = MeshBuilder().apply {
        disk("F0CB88", 0f, 0.2f, 0f, 2.9f, 2.6f, 0.2f)
        box(SAND, 0f, 0.9f, 0f, 3f, 1.6f, 2.4f)
        box(DARK_SAND, 0f, 0.7f, 1.22f, 0.8f, 1f, 0.1f)
        for (x in SIDES) for (z in SIDES) tower(x * 1.5f, 2.1f, z * 1.1f, 0.72f, roof = 0.9f)
        tower(0f, 2.7f, 0f, 0.85f, roof = 1.1f)
        box("8A5A34", 0f, 4.2f, 0f, 0.1f, 1.2f, 0.1f)
        box("FF5A4E", 0.5f, 4.5f, 0f, 0.95f, 0.55f, 0.08f)
        ball("FF8C6B", -2f, 0.35f, 2f, 0.4f, 0.2f)
        ball("FFFFFF", 2.1f, 0.35f, 1.9f, 0.35f, 0.25f)
    }

    private fun MeshBuilder.tower(x: Float, top: Float, z: Float, radius: Float, roof: Float) {
        disk(SAND, x, top, z, radius, height = top)
        cone(x, top, top + roof, z, radius + 0.14f, 8, DARK_SAND, "DDAA5C")
    }

    // endregion
    // region Winter

    fun snowman() = MeshBuilder().apply {
        disk("FFFFFF", 0f, 0.2f, 0f, 2.7f, 2.3f, 0.2f)
        ball("F5FAFF", 0f, 1.3f, 0.2f, 1.75f, 1.5f)
        ball("FFFFFF", 0f, 3.2f, 0f, 1.3f, 1.15f)
        for (i in 0..2) ball("2B3350", 0f, 3.8f - i * 0.7f, 1.15f + i * 0.2f, 0.15f)
        // Khăn quàng
        disk("E0403A", 0f, 4.15f, 0f, 1f, height = 0.35f)
        box("E0403A", 0.7f, 3.4f, 1.1f, 0.5f, 1.5f, 0.25f)
        ball("FFFFFF", 0f, 5f, -0.05f, 1.02f)
        for (side in SIDES) {
            ball("2B3350", side * 0.36f, 5.25f, 0.82f, 0.14f)
            box("8A5A34", side * 1.9f, 3.5f, 0.1f, 1.5f, 0.16f, 0.16f)
        }
        ball("FF8A2B", 0f, 5f, 1.1f, 0.2f)
        // Mũ
        disk("2F6FC4", 0f, 5.75f, -0.1f, 1.05f, height = 0.25f)
        disk("2F6FC4", 0f, 6.5f, -0.1f, 0.75f, height = 0.8f)
        ball("FFFFFF", 0f, 6.7f, -0.1f, 0.4f)
    }

    fun giftSled() = MeshBuilder().apply {
        disk("FFFFFF", 0f, 0.15f, 0f, 2.9f, 2.5f, 0.15f)
        for (side in SIDES) box("FFD23F", 0f, 0.4f, side * 1f, 4.6f, 0.22f, 0.25f)
        box("C2362F", 0f, 0.95f, 0f, 3.9f, 0.7f, 2.2f)
        box("8E2520", 0f, 1.25f, 0f, 3.4f, 0.2f, 1.8f)
        gift(-1f, -0.1f, 1.35f, 1.3f, "2F8FE0", "FFE14D")
        gift(0.55f, 0.3f, 1.15f, 1f, "3FAE49", "FF5A4E")
        gift(0.7f, -0.6f, 0.9f, 1.6f, "FF7DB5", "FFFFFF")
    }

    private fun MeshBuilder.gift(x: Float, z: Float, width: Float, height: Float, color: String, ribbon: String) {
        val middle = 1.3f + height / 2
        box(color, x, middle, z, width, height, width)
        box(ribbon, x, middle + 0.02f, z, width + 0.06f, height, 0.24f)
        box(ribbon, x, middle + 0.02f, z, 0.24f, height, width + 0.06f)
        for (side in SIDES) ball(ribbon, x + side * 0.2f, 1.45f + height, z, 0.24f)
    }

    // endregion
    // region Sakura

    fun stoneLantern() = MeshBuilder().apply {
        disk("8CCB5E", 0f, 0.12f, 0f, 2.6f, 2.3f)
        disk("9BA0B0", 0f, 0.6f, 0f, 1.25f, height = 0.6f)
        disk(STONE, 0f, 2f, 0f, 0.55f, height = 1.6f)
        box(STONE, 0f, 2.2f, 0f, 1.9f, 0.4f, 1.9f)
        box("FFD977", 0f, 2.95f, 0f, 1.2f, 1.1f, 1.2f)
        for (x in SIDES) for (z in SIDES) box("9BA0B0", x * 0.6f, 2.95f, z * 0.6f, 0.25f, 1.15f, 0.25f)
        cone(0f, 3.5f, 4.4f, 0f, 1.75f, 6, STONE, "A9AEBC")
        ball(STONE, 0f, 4.6f, 0f, 0.32f)
        for ((x, z) in listOf(-1.8f to 1f, 1.7f to 1.2f, 1.9f to -0.9f)) {
            ball("6CC644", x, 0.4f, z, 0.6f, 0.45f)
            ball("FFB3D1", x, 0.85f, z, 0.25f)
        }
    }

    fun koiPond() = MeshBuilder().apply {
        disk("6CB84A", 0f, 0.1f, 0f, 3f, 2.7f)
        disk("3FA9C9", 0f, 0.22f, 0f, 2.5f, 2.1f)
        disk("63C4DC", -0.3f, 0.24f, -0.2f, 1.7f, 1.3f, 0.03f)
        around(14) { i, c, s -> ball(if (i % 3 == 0) "A7ACB8" else "C5C9D3", c * 2.5f, 0.3f, s * 2.2f, 0.5f, 0.38f) }
        koi(0.3f, 1.05f, "FF7A2B", "FFFFFF")
        koi(-0.6f, -1.1f, "FFFFFF", "FF5A3C")
        koi(1.3f, -0.95f, "FFC23A", "FFFFFF")
        // Lá và hoa súng
        disk("4FA83A", -1.5f, 0.3f, 0.9f, 0.4f, height = 0.06f)
        ball("FFB3D1", -1.5f, 0.45f, 0.9f, 0.2f)
        // Cầu cong bắc ngang hồ
        for (i in -3..3) {
            val x = i * 0.85f
            val y = 1.1f - i * i * 0.07f
            box("D63A32", x, y, 0f, 0.84f, 0.2f, 1.35f)
            for (side in SIDES) {
                box("B92B26", x, y + 0.55f, side * 0.68f, 0.84f, 0.16f, 0.14f)
                if (i % 3 == 0) box("B92B26", x, y + 0.4f, side * 0.68f, 0.2f, 0.9f, 0.2f)
            }
        }
    }

    private fun MeshBuilder.koi(x: Float, z: Float, body: String, mark: String) {
        solid(body).sphere(x, 0.34f, z, 0.62f, 0.12f, 0.26f)
        solid(mark).sphere(x - 0.7f, 0.33f, z, 0.28f, 0.08f, 0.3f)
        sphere(x + 0.15f, 0.42f, z, 0.22f, 0.08f, 0.18f)
    }

    // endregion

    private val SIDES = intArrayOf(-1, 1)

    /** Gọi [place] cho [count] điểm chia đều quanh một vòng tròn, kèm cos và sin của góc. */
    private fun around(count: Int, place: (Int, Float, Float) -> Unit) {
        for (i in 0 until count) {
            val angle = i * 2 * PI.toFloat() / count
            place(i, cos(angle), sin(angle))
        }
    }

    /** Đĩa dày [height] có mặt trên ở độ cao [top]. */
    private fun MeshBuilder.disk(
        color: String, x: Float, top: Float, z: Float, rx: Float, rz: Float = rx, height: Float = 0.1f
    ) = solid(color).column(x, top - height, top, z, rx, rz)

    private fun MeshBuilder.ball(color: String, x: Float, y: Float, z: Float, radius: Float, ry: Float = radius) =
        solid(color).sphere(x, y, z, radius, ry, radius)

    private fun MeshBuilder.box(color: String, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float) =
        solid(color).roundedBox(x, y, z, w, h, d, minOf(0.12f, minOf(w, h, d) / 2.1f), 1)

    /** Chóp [sides] múi có đỉnh ở [top], vành ở [bottom]; các múi lần lượt lấy màu trong [colors]. */
    private fun MeshBuilder.cone(
        x: Float, bottom: Float, top: Float, z: Float, radius: Float, sides: Int, vararg colors: String
    ) {
        fun rim(i: Int) = (i * 2 * PI.toFloat() / sides).let { Vector3(x + cos(it) * radius, bottom, z + sin(it) * radius) }
        for (i in 0 until sides) {
            solid(colors[i % colors.size]).prism(bottom - 0.12f, listOf(Vector3(x, top, z), rim(i), rim(i + 1)))
        }
    }
}
