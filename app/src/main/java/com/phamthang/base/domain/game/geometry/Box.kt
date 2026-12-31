package com.phamthang.base.domain.game.geometry

import kotlin.math.abs

/** Hình chữ nhật xoay trên mặt đất, dùng để xét va chạm. */
class Box(val x: Float, val z: Float, val angle: Float, val halfWidth: Float, val halfLength: Float) {
    private val fx = forwardX(angle)
    private val fz = forwardZ(angle)

    /** Hai hình rời nhau khi có một trục cạnh nào đó tách được chúng. */
    fun overlaps(o: Box): Boolean =
        !separated(o, fx, fz) && !separated(o, -fz, fx) &&
            !separated(o, o.fx, o.fz) && !separated(o, -o.fz, o.fx)

    fun contains(px: Float, pz: Float, margin: Float = 0f): Boolean {
        val dx = px - x
        val dz = pz - z
        return abs(dx * fx + dz * fz) <= halfLength + margin && abs(dx * -fz + dz * fx) <= halfWidth + margin
    }

    /** Bốn góc trên mặt đất, đi vòng quanh hình. */
    fun corners(): List<Vec> = listOf(1f to 1f, 1f to -1f, -1f to -1f, -1f to 1f).map { (front, side) ->
        val along = front * halfLength
        val across = side * halfWidth
        Vec(x + fx * along - fz * across, z + fz * along + fx * across)
    }

    private fun separated(o: Box, ax: Float, az: Float): Boolean =
        abs((o.x - x) * ax + (o.z - z) * az) >= radius(ax, az) + o.radius(ax, az)

    private fun radius(ax: Float, az: Float): Float =
        halfLength * abs(fx * ax + fz * az) + halfWidth * abs(-fz * ax + fx * az)
}
