package com.phamthang.base.domain.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Kích thước sân chơi. Trục x sang phải, trục z xuống dưới màn hình, đơn vị xấp xỉ bề ngang một người. */
object Layout {
    const val ROW_SIZE = 4
    const val PASSENGER_GAP = 1.25f

    // Vòng tròn
    const val RING_SLOTS = 28
    const val RING_X = 0f
    const val RING_Z = -27f
    const val RING_INNER = 4.0f
    const val RING_OUTER = 9.5f
    private const val RING_FIRST_ROW = 4.9f

    /** Góc đo bằng độ theo kiểu toán học trên màn hình: 0 = phải, 90 = trên. */
    const val DOOR_ANGLE = 270f
    const val LEFT_ENTRY_ANGLE = 158f
    const val RIGHT_ENTRY_ANGLE = 22f

    // Đường chờ: cung tròn có tâm phía trên vòng tròn
    const val QUEUE_CENTER_Z = -44f
    const val QUEUE_RADIUS = 16.5f
    const val QUEUE_START_DEG = 36f
    const val QUEUE_HALF_WIDTH = 2.7f

    // Đường xe chạy và bến
    const val ROAD_TOP = -17.8f
    const val ROAD_BOTTOM = -4.2f
    const val LANE_Z = -6.6f
    const val LANE_X = 17f
    const val LANE_BOTTOM = 35.5f
    const val DOCK_Z = -12.4f
    const val DOCK_GAP = 4.5f
    const val DOCK_ANGLE = -20f
    const val DOCK_COUNT = 7
    const val DOCKS_OPEN_AT_START = 4

    const val BUS_WIDTH = 3.3f
    const val FENCE_LENGTH = 6f
    const val FENCE_WIDTH = 0.7f

    fun dockX(index: Int) = (index - (DOCK_COUNT - 1) / 2f) * DOCK_GAP

    fun ringPoint(angleDeg: Float, seat: Int, out: Vec) {
        val a = angleDeg * DEG
        val r = RING_FIRST_ROW + seat * PASSENGER_GAP
        out.set(RING_X + cos(a) * r, RING_Z - sin(a) * r)
    }

    /** Vị trí người thứ [seat] của hàng thứ [row] trong đường chờ. [side]: -1 trái, 1 phải. */
    fun queuePoint(side: Int, row: Float, seat: Int, out: Vec) {
        val offset = (seat - (ROW_SIZE - 1) / 2f) * PASSENGER_GAP
        val r = QUEUE_RADIUS + offset
        val arc = QUEUE_START_DEG * DEG + row * PASSENGER_GAP / QUEUE_RADIUS
        val limit = (PI / 2).toFloat()
        if (arc <= limit) {
            out.set(side * sin(arc) * r, QUEUE_CENTER_Z + cos(arc) * r)
        } else {
            out.set(side * r, QUEUE_CENTER_Z - (arc - limit) * QUEUE_RADIUS)
        }
    }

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
