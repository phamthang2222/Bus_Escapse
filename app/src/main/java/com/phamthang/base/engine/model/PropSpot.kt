package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.dist

/**
 * Chỗ đặt vật trang trí: hình tròn lớn nhất còn trống giữa băng chuyền, đường chờ và đường xe chạy.
 * Băng chuyền mỗi màn một hình nên khoảng trống cũng khác nhau, vật phải co theo [radius].
 */
internal class PropSpot(val x: Float, val z: Float, val radius: Float) {

    /** Tỉ lệ để một vật có bán kính [PropModels.RADIUS] nằm vừa chỗ trống. */
    val scale get() = (radius / PropModels.RADIUS).coerceAtMost(MAX_SCALE)

    companion object {
        /** Khoảng trống bên trái ([side] = 0) hoặc bên phải (1) của băng. */
        fun find(belt: Belt, hasTruck: Boolean, side: Int): PropSpot {
            val roadTop = (if (hasTruck && side == 1) GroundModel.TRUCK_BAY_TOP else Layout.ROAD_TOP) - ROAD_GAP
            val outerX = if (side == 0) LEFT_LIMIT else RIGHT_LIMIT
            val walkways = List(Belt.SAMPLES / BELT_STEP) { belt.edge(it * BELT_STEP, 0f) } +
                List(QUEUE_POINTS) { belt.queueEdge(side, it * QUEUE_STEP, 0f) }
            var best = PropSpot(0f, 0f, 0f)
            var x = INNER_LIMIT
            while (x < outerX) {
                var z = TOP_LIMIT
                while (z < roadTop) {
                    val point = Vec(if (side == 0) -x else x, z)
                    val radius = minOf(roadTop - z, outerX - x, walkways.minOf { point.distanceTo(it) } - WALKWAY_GAP)
                    if (radius > best.radius) best = PropSpot(point.x, z, radius)
                    z += SEARCH_STEP
                }
                x += SEARCH_STEP
            }
            return best
        }

        private fun Vec.distanceTo(other: Vec) = dist(x, z, other.x, other.z)

        private const val MAX_SCALE = 1.25f

        /** Nửa bề rộng lối đi của khách cộng viền đường. */
        private const val WALKWAY_GAP = Belt.HALF_WIDTH + 0.8f
        private const val ROAD_GAP = 0.8f

        // Vùng tìm. Mép phải thụt vào vì nút tốc độ nằm đè lên góc ngoài của khoảng trống này
        private const val INNER_LIMIT = 6f
        private const val LEFT_LIMIT = 16.9f
        private const val RIGHT_LIMIT = 15.5f
        private const val TOP_LIMIT = -33f

        private const val SEARCH_STEP = 0.25f
        private const val BELT_STEP = 6
        private const val QUEUE_POINTS = 60
        private const val QUEUE_STEP = 0.5f
    }
}
