package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Khối băng trong suốt bọc quanh xe cỡ [size] có nóc cao [roof]. Ba phần được vẽ với độ trong khác nhau. */
internal class IceModel(size: BusSize, roof: Float) {
    private val top = roof + 0.25f
    private val halfWidth = size.width / 2 + 0.3f
    private val halfLength = size.length / 2 + 0.3f

    fun glass() = MeshBuilder().apply {
        solid("8FE9FF").roundedBox(0f, top / 2, 0f, halfWidth * 2, top, halfLength * 2, 0.45f)
    }

    /** Ba vệt sáng chéo trên mặt khối băng. */
    fun streaks() = MeshBuilder().apply {
        solid("FFFFFF")
        val w = halfWidth - 0.25f
        for ((place, thickness) in STREAKS) {
            val z = place * halfLength * 2
            flat(
                top + 0.03f, -w, z - STREAK_SLANT, w, z + STREAK_SLANT,
                w, z + STREAK_SLANT + thickness, -w, z - STREAK_SLANT + thickness
            )
        }
    }

    /** Viền hai lớp quanh xe và bốn hạt băng nhỏ. */
    fun frame() = MeshBuilder().apply {
        solid("1598D0")
        ring(FRAME_HEIGHT, outer = 0.14f, inner = -0.16f)
        solid("E3FFFF")
        ring(FRAME_HEIGHT + 0.03f, outer = -0.14f, inner = -0.38f)
        solid("93EDFF")
        for (side in intArrayOf(-1, 1)) for (end in intArrayOf(-1, 1)) {
            sphere(side * (halfWidth - 0.2f), FRAME_HEIGHT + 0.1f, end * halfLength * 0.6f, 0.3f, 0.2f, 0.3f, 4, 4)
        }
    }

    /** Dải phẳng khép kín bo góc, nằm giữa hai đường cách mép khối băng [outer] và [inner]. */
    private fun MeshBuilder.ring(y: Float, outer: Float, inner: Float) {
        val outside = roundedEdge(outer)
        val inside = roundedEdge(inner)
        for (i in outside.indices) {
            val next = (i + 1) % outside.size
            val (ax, az) = outside[i]
            val (bx, bz) = outside[next]
            val (cx, cz) = inside[next]
            val (dx, dz) = inside[i]
            flat(y, ax, az, bx, bz, cx, cz, dx, dz)
        }
    }

    private fun roundedEdge(offset: Float): List<Pair<Float, Float>> {
        val radius = CORNER + offset
        return CORNERS.flatMapIndexed { corner, (sideX, sideZ) ->
            List(CORNER_STEPS + 1) { step ->
                val angle = (corner + step / CORNER_STEPS.toFloat()) * PI.toFloat() / 2
                Pair(sideX * (halfWidth - CORNER) + cos(angle) * radius, sideZ * (halfLength - CORNER) + sin(angle) * radius)
            }
        }
    }

    private companion object {
        const val CORNER = 0.6f
        const val CORNER_STEPS = 4
        const val FRAME_HEIGHT = 2f
        const val STREAK_SLANT = 0.9f
        val CORNERS = listOf(1 to 1, -1 to 1, -1 to -1, 1 to -1)
        val STREAKS = listOf(-0.30f to 0.55f, -0.12f to 0.20f, 0.26f to 0.55f)
    }
}
