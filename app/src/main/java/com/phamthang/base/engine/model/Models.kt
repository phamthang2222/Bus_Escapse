package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.forwardX
import com.phamthang.base.domain.game.geometry.forwardZ
import com.phamthang.base.domain.game.skill.TowTruck
import com.phamthang.base.engine.render.MeshBuilder

/** Các mô hình của sân chơi. Xe và người nhìn về -z. */
internal object Models {
    private const val GLASS = "2B3350"
    private const val FENCE_STRIPES = 6

    /** Nửa bề ngang lối đi từ băng chuyền xuống đường. */
    private const val EXIT_HALF_WIDTH = 3.4f

    /** Mép trên của hốc chứa đầu Truck, lõm vào quảng trường. */
    private const val TRUCK_BAY_TOP = -23.7f
    private const val BELT_STEP = 6
    private const val QUEUE_STEP = 0.8f

    /** Phần đường chờ đủ dài để ra khỏi mép trên màn hình. */
    private const val QUEUE_LENGTH = 40f

    /** Nửa chiều dài ô chờ; dài hơn mọi xe nên đuôi ô luôn nằm ngoài màn hình. */
    const val WAITING_SLOT_HALF = 9f

    fun person() = MeshBuilder().apply {
        paint(0.8f)
        for (side in intArrayOf(-1, 1)) limb(side).sphere(side * 0.21f, 0.34f, 0f, 0.17f, 0.4f, 0.2f, 3, 5)
        for (side in intArrayOf(-1, 1)) limb(side * 2).sphere(side * 0.5f, 1.0f, 0f, 0.13f, 0.36f, 0.15f, 3, 5)
        limb(0).paint(0.92f).sphere(0f, 0.98f, 0f, 0.46f, 0.56f, 0.4f, 4, 7)
        paint().sphere(0f, 1.78f, 0f, 0.62f, 0.62f, 0.62f, 6, 10)
    }

    fun bus(length: Float) = MeshBuilder().apply {
        val half = length / 2
        val w = Layout.BUS_WIDTH - 0.3f
        // Gầm, thân dưới, dải kính, mái
        solid("33364A").roundedBox(0f, 0.55f, 0f, w - 0.1f, 0.5f, length - 0.15f, 0.15f, 1)
        paint().roundedBox(0f, 1.25f, 0f, w, 1.3f, length, 0.34f)
        solid(GLASS).roundedBox(0f, 2.15f, 0f, w - 0.08f, 1.2f, length - 0.16f, 0.3f)
        paint(1.06f).roundedBox(0f, 2.98f, 0f, w, 0.62f, length - 0.06f, 0.3f)
        // Khung giữa các cửa kính
        val windows = if (length > 6f) 5 else 3
        val from = -half + 1.5f
        val to = half - 0.35f
        paint(0.96f)
        for (i in 0..windows) {
            roundedBox(0f, 2.15f, from + (to - from) * i / windows, w - 0.01f, 1.2f, 0.2f, 0.05f, 1)
        }
        // Sọc trắng, cản, đèn
        solid("FFFFFF").roundedBox(0f, 1.38f, 0f, w + 0.03f, 0.16f, length - 0.75f, 0.04f, 1)
        solid("454960").roundedBox(0f, 0.72f, -half, w - 0.3f, 0.32f, 0.3f, 0.1f, 1)
        roundedBox(0f, 0.72f, half, w - 0.3f, 0.32f, 0.3f, 0.1f, 1)
        for (side in intArrayOf(-1, 1)) {
            solid("FFF6C8").roundedBox(side * (w / 2 - 0.5f), 1.15f, -half, 0.52f, 0.36f, 0.2f, 0.09f, 1)
            solid("FF4B3E").roundedBox(side * (w / 2 - 0.45f), 1.2f, half, 0.4f, 0.42f, 0.16f, 0.07f, 1)
            solid(GLASS).roundedBox(side * (w / 2 + 0.16f), 2.2f, -half + 0.35f, 0.2f, 0.5f, 0.3f, 0.09f, 1)
            for (z in floatArrayOf(-half + 1.35f, half - 1.35f)) {
                solid("22242F").wheel(side * (w / 2 - 0.12f), 0.55f, z, 0.55f, 0.42f)
                solid("C9CDDD").wheel(side * (w / 2 + 0.09f), 0.55f, z, 0.26f, 0.04f, 10)
            }
        }
        // Mũi tên chỉ hướng trên mái
        roofArrow(3.305f)
    }

    /** Mũi tên trắng viền đậm chỉ hướng chạy, nằm phẳng ở độ cao [y], tâm lùi về sau [z]. */
    fun MeshBuilder.roofArrow(y: Float, z: Float = 0f, scale: Float = 1f) {
        arrow("2B3350", 0.17f, y, z, scale)
        arrow("FFFFFF", 0f, y + 0.012f, z, scale)
    }

    private fun MeshBuilder.arrow(color: String, grow: Float, y: Float, z: Float, scale: Float) {
        solid(color)
        rect((-0.27f - grow) * scale, z - 0.55f * scale, (0.27f + grow) * scale, z + (0.95f + grow) * scale, y)
        val wing = (0.82f + grow * 1.7f) * scale
        val base = z + (-0.5f + grow) * scale
        flat(y, 0f, z + (-1.65f - grow * 1.6f) * scale, wing, base, -wing, base)
    }

    /** Rào chắn, đặt dọc trục z. [stripe] và [other] là hai màu sọc xen kẽ. */
    fun fence(stripe: String, other: String) = MeshBuilder().apply {
        val length = Layout.FENCE_LENGTH
        val part = length / FENCE_STRIPES
        for (i in 0 until FENCE_STRIPES) {
            solid(if (i % 2 == 0) stripe else other)
            roundedBox(0f, 1.35f, -length / 2 + part * (i + 0.5f), 0.5f, 0.85f, part, 0.08f, 1)
        }
        for (side in intArrayOf(-1, 1)) {
            solid("5A5D73").roundedBox(0f, 0.6f, side * (length / 2 - 0.45f), 0.62f, 1.2f, 0.5f, 0.1f, 1)
            roundedBox(0f, 0.12f, side * (length / 2 - 0.45f), 1.5f, 0.24f, 0.7f, 0.1f, 1)
        }
    }

    /** Lớp băng phủ quanh mái xe; giữa mái để hở cho thấy màu và mũi tên. */
    fun ice(length: Float, width: Float) = MeshBuilder().apply {
        val half = length / 2
        val w = width / 2
        solid("D8F2FF")
        for (side in intArrayOf(-1, 1)) {
            roundedBox(side * (w - 0.2f), 2.6f, 0f, 0.75f, 1.7f, length + 0.25f, 0.3f)
            roundedBox(0f, 2.6f, side * (half - 0.1f), w * 2 - 0.3f, 1.7f, 0.75f, 0.3f)
        }
        solid("FFFFFF")
        for (side in intArrayOf(-1, 1)) for (end in intArrayOf(-1, 1)) {
            sphere(side * (w - 0.25f), 3.35f, end * (half - 0.3f), 0.62f, 0.45f, 0.62f, 4, 8)
        }
        // Trụ băng rủ xuống hông xe
        solid("B5E3FA")
        for (side in intArrayOf(-1, 1)) for (i in -1..1) {
            sphere(side * (w + 0.05f), 1.6f, i * half * 0.62f, 0.2f, 0.75f, 0.24f, 4, 6)
        }
    }

    fun particle() = MeshBuilder().paint().sphere(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, 4, 7)

    /** Mặt đất vẽ theo hình [belt]; màn có Truck thì có thêm hốc cho đầu xe ở ô lớn. */
    fun ground(belt: Belt, hasTruck: Boolean, theme: MapTheme) = MeshBuilder().apply {
        if (theme.backdrop == null) plaza()
        // Lối đi: viền trắng trước, mặt đường sau
        for ((color, grow) in listOf(theme.roadRim to 0.62f, theme.roadEdge to 0.4f)) {
            walkway(color, grow, belt)
            if (hasTruck) truckBay(color, grow)
        }
        walkway(theme.road, 0f, belt)
        island(theme.roadEdge, belt, -Belt.HALF_WIDTH)
        island(theme.island, belt, -Belt.HALF_WIDTH - 0.4f)
        // Đường xe chạy
        solid(theme.roadEdge).rect(-90f, Layout.ROAD_TOP - 0.4f, 90f, Layout.ROAD_BOTTOM + 0.4f)
        solid(theme.road).rect(-90f, Layout.ROAD_TOP, 90f, Layout.ROAD_BOTTOM)
        rect(-EXIT_HALF_WIDTH, Belt.BOTTOM - 1f, EXIT_HALF_WIDTH, Layout.ROAD_TOP + 0.5f)
        if (hasTruck) truckBay(theme.road, 0f)
        solid(theme.laneMark)
        var x = -60f
        while (x < 60f) { rect(x, Layout.ROAD_BOTTOM - 0.95f, x + 1.4f, Layout.ROAD_BOTTOM - 0.65f); x += 3.2f }
    }

    /** Quảng trường lát gạch và bãi đỗ. */
    private fun MeshBuilder.plaza() {
        // Quảng trường lát gạch
        solid("DDE5F8").rect(-90f, -120f, 90f, Layout.ROAD_TOP)
        solid("CFD9F2")
        var x = -60f
        while (x <= 60f) { rect(x - 0.06f, -100f, x + 0.06f, Layout.ROAD_TOP); x += 3f }
        var z = -99f
        while (z < Layout.ROAD_TOP) { rect(-60f, z - 0.06f, 60f, z + 0.06f); z += 3f }
        // Bãi đỗ
        solid("CDD0E8").rect(-90f, Layout.ROAD_BOTTOM, 90f, 90f)
    }

    private fun MeshBuilder.truckBay(color: String, grow: Float) {
        solid(color).rect(EXIT_HALF_WIDTH - grow, TRUCK_BAY_TOP - grow, 90f, Layout.ROAD_TOP + 0.5f)
    }

    /** Khoảng sân ở giữa băng chuyền. */
    private fun MeshBuilder.island(color: String, belt: Belt, offset: Float) {
        solid(color)
        val middle = (belt.edge(0, 0f).z + belt.edge(Belt.SAMPLES / 2, 0f).z) / 2
        for (i in 0 until Belt.SAMPLES step BELT_STEP) {
            val a = belt.edge(i, offset)
            val b = belt.edge(i + BELT_STEP, offset)
            flat(0f, 0f, middle, a.x, a.z, b.x, b.z)
        }
    }

    /** Mặt băng chuyền, hai đường chờ và lối đi xuống đường, nới ra mỗi bên [grow]. */
    private fun MeshBuilder.walkway(color: String, grow: Float, belt: Belt) {
        solid(color)
        val inner = -Belt.HALF_WIDTH - 0.1f
        val outer = Belt.HALF_WIDTH + grow
        for (i in 0 until Belt.SAMPLES step BELT_STEP) {
            val next = i + BELT_STEP
            quad(belt.edge(i, inner), belt.edge(i, outer), belt.edge(next, outer), belt.edge(next, inner))
        }
        rect(-EXIT_HALF_WIDTH - grow, Belt.BOTTOM - 1f, EXIT_HALF_WIDTH + grow, Layout.ROAD_TOP)
        for (side in 0..1) {
            // Bắt đầu lùi vào trong băng một chút để hai phần liền nhau
            var from = -1.4f
            while (from < QUEUE_LENGTH) {
                val to = from + QUEUE_STEP
                quad(belt.queueEdge(side, from, -outer), belt.queueEdge(side, from, outer), belt.queueEdge(side, to, outer), belt.queueEdge(side, to, -outer))
                from = to
            }
        }
    }

    private fun MeshBuilder.quad(a: Vec, b: Vec, c: Vec, d: Vec) = flat(0f, a.x, a.z, b.x, b.z, c.x, c.z, d.x, d.z)

    /** Ô bến, vẽ ở gốc tọa độ, chưa xoay. */
    fun openDock(theme: MapTheme) = MeshBuilder().apply {
        solid(theme.dock).rect(-1.75f, -3.2f, 1.75f, 3.2f)
        solid("FFFFFF")
        dashes(1.75f, 3.2f)
    }

    /** Ô chờ của skill kéo xe, viền vàng; nằm ngang, đầu quay sang trái. */
    fun waitingSlot() = MeshBuilder().apply {
        solid("7A788F").rect(-1.95f, -WAITING_SLOT_HALF, 1.95f, WAITING_SLOT_HALF)
        solid("FFC83D")
        dashes(1.95f, WAITING_SLOT_HALF)
    }

    /** Xe kéo màu trắng để không lẫn với màu xe nào, đuôi có cần cẩu và móc. */
    fun towTruck() = MeshBuilder().apply {
        val half = TowTruck.LENGTH / 2
        val w = 2.6f
        solid("33364A").roundedBox(0f, 0.6f, 0f, w - 0.1f, 0.5f, TowTruck.LENGTH - 0.1f, 0.15f, 1)
        // Đầu xe, kính, thùng sau
        solid("F4F6FC").roundedBox(0f, 1.35f, -half + 1.1f, w, 1.3f, 2.1f, 0.34f)
        solid(GLASS).roundedBox(0f, 2.15f, -half + 1.25f, w - 0.15f, 0.95f, 1.6f, 0.28f)
        solid("FFFFFF").roundedBox(0f, 2.7f, -half + 1.3f, w - 0.1f, 0.4f, 1.6f, 0.18f)
        solid("F4F6FC").roundedBox(0f, 1.15f, 1.1f, w, 0.6f, 2.3f, 0.16f, 1)
        // Đèn quay, cần cẩu, móc
        solid("FF8A1F").roundedBox(0f, 3.02f, -half + 1.3f, 1.5f, 0.3f, 0.45f, 0.12f, 1)
        solid("F2473C").roundedBox(0f, 1.95f, 0.5f, 0.6f, 1.2f, 0.6f, 0.12f, 1)
        roundedBox(0f, 2.55f, 1.45f, 0.5f, 0.35f, 2.4f, 0.12f, 1)
        solid("454960").roundedBox(0f, 1.8f, half + 0.2f, 0.2f, 1.3f, 0.2f, 0.06f, 1)
        for (side in intArrayOf(-1, 1)) {
            solid("FFF6C8").roundedBox(side * (w / 2 - 0.45f), 1.15f, -half, 0.5f, 0.34f, 0.2f, 0.09f, 1)
            for (z in floatArrayOf(-half + 1f, half - 0.9f)) solid("22242F").wheel(side * (w / 2 - 0.08f), 0.55f, z, 0.55f, 0.42f)
        }
    }

    /** Một mắt xích dài theo trục z. Mắt nằm ngang và mắt dựng đứng xếp xen nhau thành dây xích. */
    fun chainLink(isFlat: Boolean) = MeshBuilder().apply {
        solid("F1F3FA")
        if (!isFlat) {
            roundedBox(0f, 0.06f, 0f, 0.28f, 0.65f, 1.04f, 0.13f, 1)
            return@apply
        }
        for (side in intArrayOf(-1, 1)) {
            roundedBox(side * 0.4f, 0f, 0f, 0.26f, 0.26f, 1.24f, 0.1f, 1)
            roundedBox(0f, 0f, side * 0.55f, 0.9f, 0.26f, 0.26f, 0.1f, 1)
        }
    }

    /** Khoen vàng giữ đầu dây xích trên mái xe. */
    fun chainHook() = MeshBuilder().apply {
        solid("33364A").sphere(0f, 0f, 0f, 0.8f, 0.22f, 0.8f, 4, 16)
        solid("FFC83D").sphere(0f, 0.14f, 0f, 0.55f, 0.22f, 0.55f, 4, 16)
    }

    fun lockedDock(theme: MapTheme) = MeshBuilder().apply {
        solid(theme.lockedDock).rect(-1.75f, -3.2f, 1.75f, 3.2f)
        solid(theme.lockedMark)
        dashes(1.75f, 3.2f)
        // Dấu cộng được xoay ngược lại để luôn đứng thẳng trên màn hình
        solid("FFFFFF").disc(0f, 0f, 1.22f)
        solid("2FBF4A").disc(0f, 0f, 1.02f)
        solid("FFFFFF")
        plusBar(0.66f, 0.17f)
        plusBar(0.17f, 0.66f)
    }

    private fun MeshBuilder.plusBar(halfW: Float, halfH: Float) {
        val a = -Layout.DOCK_ANGLE
        val points = FloatArray(8)
        val corners = floatArrayOf(-halfW, -halfH, halfW, -halfH, halfW, halfH, -halfW, halfH)
        for (i in 0 until 4) {
            points[2 * i] = -corners[2 * i] * forwardZ(a) - corners[2 * i + 1] * forwardX(a)
            points[2 * i + 1] = corners[2 * i] * forwardX(a) - corners[2 * i + 1] * forwardZ(a)
        }
        flat(0f, *points)
    }

    /** Viền nét đứt: [acrossCount] nét ở mỗi đầu ô và [alongCount] nét dọc mỗi bên. */
    fun MeshBuilder.dashes(halfW: Float, halfL: Float, acrossCount: Int = 3, alongCount: Int = 5, thick: Float = 0.09f) {
        for (i in 0 until alongCount) {
            val z = -halfL + (i + 0.2f) * halfL * 2 / alongCount
            for (s in intArrayOf(-1, 1)) rect(s * halfW - thick, z, s * halfW + thick, z + halfL * 2 / alongCount * 0.6f)
        }
        for (i in 0 until acrossCount) {
            val x = -halfW + (i + 0.2f) * halfW * 2 / acrossCount
            for (s in intArrayOf(-1, 1)) rect(x, s * halfL - thick, x + halfW * 2 / acrossCount * 0.6f, s * halfL + thick)
        }
    }
}
