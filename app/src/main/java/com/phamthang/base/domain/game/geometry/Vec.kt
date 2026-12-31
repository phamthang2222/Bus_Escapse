package com.phamthang.base.domain.game.geometry

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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

/** Góc của hướng (dx, dz): 0 = lên, 90 = phải. */
internal fun headingOf(dx: Float, dz: Float) = atan2(dx, -dz) / Layout.DEG
