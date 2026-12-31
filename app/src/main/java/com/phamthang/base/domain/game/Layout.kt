package com.phamthang.base.domain.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Kích thước sân chơi. Trục x sang phải, trục z xuống dưới màn hình, đơn vị xấp xỉ bề ngang một người. */
object Layout {
    /** Khách đi theo cặp cùng màu; mỗi hàng ngang của băng chuyền có hai cặp. */
    const val PAIR_SIZE = 2
    const val PAIRS_PER_ROW = 2

    // Đường xe chạy và bến
    const val ROAD_TOP = -20.6f
    const val ROAD_BOTTOM = -4.2f
    const val LANE_Z = -6.6f
    const val LANE_X = 17f
    const val LANE_BOTTOM = 35.5f
    const val DOCK_Z = -14.2f
    const val DOCK_GAP = 4.5f
    const val DOCK_ANGLE = -20f
    const val DOCK_COUNT = 7
    const val DOCKS_OPEN_AT_START = 4

    // Màn có Truck: 5 ô thường dồn sang trái, ô lớn ở bên phải
    const val TRUCK_DOCK = 5
    const val TRUCK_DOCK_X = 11.4f
    const val TRUCK_DOCK_Z = -15.8f
    const val TRUCK_DOCK_WIDTH = 6.9f
    const val TRUCK_DOCK_LENGTH = 13f
    private const val FIRST_DOCK_X_WITH_TRUCK = -13.7f
    private const val DOCK_GAP_WITH_TRUCK = 4.2f

    const val BUS_WIDTH = 3.3f
    const val FENCE_LENGTH = 6f
    const val FENCE_WIDTH = 0.7f

    fun dockCount(hasTruck: Boolean) = if (hasTruck) TRUCK_DOCK + 1 else DOCK_COUNT

    fun dockX(index: Int, hasTruck: Boolean) = when {
        !hasTruck -> (index - (DOCK_COUNT - 1) / 2f) * DOCK_GAP
        index == TRUCK_DOCK -> TRUCK_DOCK_X
        else -> FIRST_DOCK_X_WITH_TRUCK + index * DOCK_GAP_WITH_TRUCK
    }

    fun dockZ(index: Int, hasTruck: Boolean) = if (hasTruck && index == TRUCK_DOCK) TRUCK_DOCK_Z else DOCK_Z

    const val DEG = (PI / 180).toFloat()
}

class Vec(var x: Float = 0f, var z: Float = 0f) {
    fun set(x: Float, z: Float) {
        this.x = x
        this.z = z
    }
}

internal fun dist(ax: Float, az: Float, bx: Float, bz: Float): Float {
    val dx = ax - bx
    val dz = az - bz
    return sqrt(dx * dx + dz * dz)
}

/** Hướng tiến của góc [angle] (0 = lên, 90 = phải). */
internal fun forwardX(angle: Float) = sin(angle * Layout.DEG)
internal fun forwardZ(angle: Float) = -cos(angle * Layout.DEG)
