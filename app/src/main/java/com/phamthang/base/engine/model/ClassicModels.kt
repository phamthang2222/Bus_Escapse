package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.engine.model.Models.dashes
import com.phamthang.base.engine.model.Models.roofArrow
import com.phamthang.base.engine.render.Cut
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Bốn dáng xe của skin classic, mỗi cỡ một dáng. */
internal object ClassicModels {
    private const val GLASS = "2B3350"

    val EXHAUST = Exhaust(across = 2.85f, forward = 2.35f, height = 5.4f)

    fun model(size: BusSize) = when (size) {
        BusSize.MINI -> mini(size.length)
        BusSize.SMALL -> van(size.length)
        BusSize.BIG -> Models.bus(size.length)
        BusSize.TRUCK -> truck(size.length, size.width)
    }

    /** Độ cao mái xe, chỗ đặt các dấu như chìa khóa hay dấu hỏi. */
    fun roofHeight(size: BusSize) = when (size) {
        BusSize.MINI -> 2.5f
        BusSize.SMALL -> 2.95f
        BusSize.BIG -> 3.3f
        BusSize.TRUCK -> 4.2f
    }

    fun markFromTail(size: BusSize) = if (size == BusSize.MINI) 0.55f else 1.05f

    /** 4 chỗ: xe con đầu tròn, thấy nắp máy, kính trước, kính sau và cốp. */
    private fun mini(length: Float) = MeshBuilder().apply {
        val h = length / 2
        val w = 2.9f
        solid("33364A").roundedBox(0f, 0.5f, 0f, w - 0.2f, 0.4f, length - 0.2f, 0.15f, 1)
        paint(0.97f).roundedBox(0f, 1.0f, 0f, w, 0.95f, length, 0.42f, 3)
        solid(GLASS).loft(
            Cut(-h + 0.75f, 1.02f, 1.35f, 1.5f), Cut(-h + 1.35f, 1.2f, 1.35f, 2.2f),
            Cut(h - 0.75f, 1.2f, 1.35f, 2.2f), Cut(h - 0.25f, 1.05f, 1.35f, 1.55f), square = 5f, taper = 0.1f
        )
        paint(1.06f).roundedBox(0f, 2.24f, 0.28f, 2.3f, 0.36f, length - 2.0f, 0.18f)
        for (s in intArrayOf(-1, 1)) {
            solid("FFF6C8").sphere(s * 0.98f, 1.12f, -h + 0.06f, 0.3f, 0.27f, 0.16f, 5, 10)
            solid("FF4B3E").roundedBox(s * 1.0f, 1.15f, h, 0.36f, 0.32f, 0.12f, 0.05f, 1)
            solid(GLASS).roundedBox(s * (w / 2 + 0.12f), 1.55f, -h + 1.3f, 0.26f, 0.26f, 0.26f, 0.1f, 1)
            for (z in floatArrayOf(-h + 0.95f, h - 0.95f)) {
                solid("22242F").wheel(s * (w / 2 - 0.05f), 0.5f, z, 0.5f, 0.36f)
                solid("C9CDDD").wheel(s * (w / 2 + 0.14f), 0.5f, z, 0.26f, 0.04f, 10)
            }
        }
        solid("454960").roundedBox(0f, 0.65f, -h, w - 0.7f, 0.26f, 0.22f, 0.08f, 1)
        roofArrow(2.43f, 0.3f, 0.72f)
    }

    /** 6 chỗ: xe van mũi ngắn, kính trước nghiêng, giá nóc hai bên. */
    private fun van(length: Float) = MeshBuilder().apply {
        val h = length / 2
        val w = 3.0f
        solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.1f, 0.5f, length - 0.2f, 0.15f, 1)
        paint().roundedBox(0f, 1.15f, 0f, w, 1.15f, length, 0.4f, 3)
        solid(GLASS).loft(
            Cut(-h + 0.55f, 1.2f, 1.55f, 1.75f), Cut(-h + 1.35f, 1.36f, 1.55f, 2.7f),
            Cut(h - 0.3f, 1.4f, 1.55f, 2.7f), Cut(h - 0.06f, 1.3f, 1.55f, 2.35f), square = 7f, taper = 0.06f
        )
        paint(0.96f)
        for (z in floatArrayOf(-0.35f, 1.35f)) roundedBox(0f, 2.05f, z, w - 0.12f, 1.0f, 0.2f, 0.05f, 1)
        paint(1.06f).roundedBox(0f, 2.68f, 0.52f, w - 0.22f, 0.42f, length - 1.5f, 0.2f)
        for (s in intArrayOf(-1, 1)) {
            // Giá nóc
            solid("F4F6FC").roundedBox(s * 1.12f, 3.02f, 0.55f, 0.16f, 0.16f, length - 2.2f, 0.06f, 1)
            solid("FFF6C8").roundedBox(s * 0.98f, 1.2f, -h, 0.5f, 0.32f, 0.2f, 0.09f, 1)
            solid("FF4B3E").roundedBox(s * 1.2f, 1.45f, h, 0.26f, 0.7f, 0.14f, 0.06f, 1)
            solid(GLASS).roundedBox(s * (w / 2 + 0.14f), 1.95f, -h + 0.95f, 0.22f, 0.4f, 0.28f, 0.09f, 1)
            for (z in floatArrayOf(-h + 1.15f, h - 1.15f)) {
                solid("22242F").wheel(s * (w / 2 - 0.1f), 0.55f, z, 0.55f, 0.4f)
                solid("C9CDDD").wheel(s * (w / 2 + 0.11f), 0.55f, z, 0.27f, 0.04f, 10)
            }
        }
        solid("454960").roundedBox(0f, 0.72f, -h, w - 0.5f, 0.3f, 0.26f, 0.1f, 1)
        roofArrow(2.9f, 0.5f, 0.88f)
    }

    /** 30 chỗ: xe ben mỏ hầm hố. Cabin cao, cản thép, dàn đèn nóc, hai ống xả, thùng gân dày, sáu bánh gai lớn. */
    private fun truck(length: Float, width: Float) = MeshBuilder().apply {
        val h = length / 2
        val body = width - 1.5f
        solid("262A3B").roundedBox(0f, 1.35f, 0f, body - 1.2f, 0.7f, length - 0.8f, 0.15f, 1)
        // Mũi xe vuông, nắp máy có khe hút gió
        paint(0.98f).roundedBox(0f, 2.2f, -h + 1.35f, body - 0.5f, 1.9f, 2.3f, 0.4f, 3)
        paint(1.08f).roundedBox(0f, 3.2f, -h + 1.35f, 1.7f, 0.35f, 1.7f, 0.14f, 2)
        solid("22242F")
        for (i in -1..1) roundedBox(i * 0.45f, 3.38f, -h + 1.25f, 0.2f, 0.08f, 1.05f, 0.03f, 1)
        // Vè bánh trước
        paint(0.9f)
        for (s in intArrayOf(-1, 1)) roundedBox(s * (width / 2 - 0.62f), 2.45f, -h + 2.0f, 1.24f, 0.4f, 2.7f, 0.18f, 2)
        // Cabin
        paint().roundedBox(0f, 2.75f, -h + 3.15f, body + 0.05f, 2.5f, 1.9f, 0.4f, 3)
        solid(GLASS).loft(
            Cut(-h + 2.0f, 1.95f, 3.0f, 3.2f), Cut(-h + 2.55f, 1.95f, 3.0f, 4.15f),
            Cut(-h + 4.0f, 1.95f, 3.0f, 4.15f), Cut(-h + 4.1f, 1.9f, 3.0f, 4.0f), square = 8f, taper = 0.05f
        )
        paint(1.08f).roundedBox(0f, 4.2f, -h + 3.3f, body - 0.75f, 0.42f, 1.6f, 0.18f)
        // Dàn đèn nóc
        solid("22242F").roundedBox(0f, 4.42f, -h + 2.62f, body - 0.9f, 0.3f, 0.5f, 0.1f, 1)
        for (i in 0..4) solid("FFF0A8").sphere((i - 2) * 0.72f, 4.62f, -h + 2.58f, 0.27f, 0.2f, 0.27f, 4, 10)
        // Cản thép và lưới tản nhiệt
        solid("3A3F55").roundedBox(0f, 1.15f, -h + 0.12f, width - 0.7f, 0.85f, 0.6f, 0.18f, 2)
        for (i in 0..5) {
            solid(if (i % 2 == 0) "FFC414" else "22242F")
            roundedBox((i - 2.5f) * 0.86f, 1.6f, -h + 0.1f, 0.84f, 0.1f, 0.5f, 0.03f, 1)
        }
        solid("D7DBE8")
        for (i in -2..2) roundedBox(i * 0.52f, 2.25f, -h + 0.18f, 0.26f, 1.0f, 0.16f, 0.06f, 1)
        // Thùng: đáy tối, thành dày, gờ sáng và gân
        val from = -h + 4.55f
        val bed = h - from
        val mid = from + bed / 2
        val half = body / 2 + 0.2f
        paint(0.55f).roundedBox(0f, 2.0f, mid, body + 0.2f, 0.8f, bed, 0.12f, 1)
        for (s in intArrayOf(-1, 1)) {
            paint(0.96f).roundedBox(s * half, 2.95f, mid, 0.55f, 2.5f, bed, 0.16f, 2)
            paint(1.12f).roundedBox(s * half, 4.2f, mid, 0.75f, 0.32f, bed + 0.1f, 0.14f, 2)
        }
        paint(0.96f).roundedBox(0f, 3.1f, from + 0.2f, body + 0.9f, 2.7f, 0.55f, 0.16f, 2)
        paint(1.12f).roundedBox(0f, 4.42f, from - 0.05f, body + 1.1f, 0.34f, 1.1f, 0.15f, 2)
        paint(0.96f).roundedBox(0f, 2.75f, h - 0.25f, body + 0.9f, 2.1f, 0.5f, 0.16f, 2)
        paint(1.12f).roundedBox(0f, 3.85f, h - 0.25f, body + 1.05f, 0.32f, 0.7f, 0.14f, 2)
        paint(0.84f)
        for (s in intArrayOf(-1, 1)) for (i in 0..4) {
            roundedBox(s * (half + 0.3f), 2.9f, from + 0.75f + i * (bed - 1.5f) / 4, 0.3f, 2.3f, 0.36f, 0.08f, 1)
        }
        for (s in intArrayOf(-1, 1)) {
            // Ống xả mạ sáng
            solid("C9CDDD").roundedBox(s * (body / 2 + 0.42f), 3.7f, -h + 3.95f, 0.42f, 2.9f, 0.42f, 0.18f, 2)
            solid("22242F").roundedBox(s * (body / 2 + 0.42f), 5.16f, -h + 3.95f, 0.3f, 0.06f, 0.3f, 0.02f, 1)
            solid("FFF6C8").roundedBox(s * 1.75f, 2.3f, -h + 0.22f, 0.72f, 0.62f, 0.3f, 0.12f, 2)
            solid("FF4B3E").roundedBox(s * 1.9f, 1.9f, h, 0.7f, 0.4f, 0.16f, 0.06f, 1)
            solid(GLASS).roundedBox(s * (body / 2 + 0.55f), 3.5f, -h + 2.45f, 0.5f, 0.85f, 0.36f, 0.12f, 1)
            for (z in floatArrayOf(-h + 2.0f, h - 4.35f, h - 1.6f)) {
                solid("1D1F29").wheel(s * (width / 2 - 0.38f), 1.32f, z, 1.24f, 0.76f, 20)
                // Gai lốp
                solid("33374A")
                for (k in 0 until 10) {
                    val a = k * PI.toFloat() / 5
                    roundedBox(s * (width / 2 - 0.38f), 1.32f + sin(a) * 1.25f, z + cos(a) * 1.25f, 0.7f, 0.26f, 0.26f, 0.06f, 1)
                }
                solid("FFC83D").wheel(s * (width / 2 + 0.02f), 1.32f, z, 0.62f, 0.06f, 14)
            }
        }
        roofArrow(2.45f, mid + 0.55f, 1.9f)
    }

    /** Ô lớn: nền đậm và viền nét đứt như ô thường. */
    fun truckDock(theme: MapTheme) = MeshBuilder().apply {
        val w = Layout.TRUCK_DOCK_WIDTH / 2
        val l = Layout.TRUCK_DOCK_LENGTH / 2
        solid(theme.dock).rect(-w, -l, w, l)
        solid("FFFFFF").dashes(w, l, acrossCount = 4, alongCount = 7, thick = 0.14f)
    }
}
