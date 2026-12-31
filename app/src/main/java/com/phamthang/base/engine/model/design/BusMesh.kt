package com.phamthang.base.engine.model.design

import com.badlogic.gdx.math.MathUtils.lerp
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.engine.render.MeshBuilder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Hình dạng vỏ xe buýt. Mặt cắt ngang cho bởi [sideWidth] và [sideHeight] theo vị trí từ giữa nóc (0) ra mép dưới (1).
 * [frontSlope] và [backSlope] là độ cao nóc theo khoảng cách tới mũi xe và đuôi xe, tính từ độ cao [belt] trở lên.
 * [frontRound] và [backRound] là bán kính bo tròn hai đầu khi nhìn từ trên.
 */
internal class BusHull(
    val nose: Float, val rear: Float, val roof: Float, val belt: Float,
    val sideWidth: FloatArray, val sideHeight: FloatArray, val frontSlope: FloatArray, val backSlope: FloatArray,
    val frontRound: Float, val backRound: Float, val frontEnd: Float = 66f, val backStart: Float = rear - 34f
)

/** Xe có vỏ dáng xe buýt, dùng chung cho các skin vẽ trên thân xe buýt. */
internal abstract class BusMesh(mesh: MeshBuilder, shape: DesignShape, protected val hull: BusHull) : DesignMesh(mesh, shape) {

    /** Điểm trên vỏ xe: [t] chạy từ mép dưới bên trái (-1) qua giữa nóc (0) sang mép dưới bên phải (1). */
    protected fun hullPoint(t: Float, along: Float): Vector3 {
        val u = abs(t)
        val front = along - hull.nose
        val back = hull.rear - along
        val height = table(u, hull.sideHeight)
        val top = min(table(front, hull.frontSlope), table(back, hull.backSlope))
        val narrow = roundEnd(front, hull.frontRound) * roundEnd(back, hull.backRound)
        val belt = hull.belt
        return at(
            sign(t) * table(u, hull.sideWidth) * narrow,
            if (height <= belt) height else belt + (height - belt) * (top - belt) / (hull.roof - belt),
            along
        )
    }

    /** Hai đầu xe bo tròn khi nhìn từ trên. */
    private fun roundEnd(distance: Float, radius: Float): Float {
        val t = 1f - (distance / radius).coerceIn(0f, 1f)
        return END_WIDTH + (1f - END_WIDTH) * sqrt(1f - t * t)
    }

    private fun core(p: Vector3) = at(0f, 45f, 0f).also { it.z = p.z.coerceIn(shape.z(60f), shape.z(hull.rear - 40f)) }

    protected fun shell() {
        val stops = floatArrayOf(0f, hull.nose, .34f, hull.frontEnd, .66f, hull.backStart, 1f, hull.rear)
        val shades = floatArrayOf(0f, 1.05f, .42f, 1.15f, .5f, .95f, .76f, .95f, .84f, 1.12f, 1f, .8f)
        mesh.surface(24, 18, ::core, shade = { u -> mesh.paint(table(abs(u * 2 - 1), shades)) }) { u, v ->
            hullPoint(u * 2 - 1, table(v, stops))
        }
        // Bịt hai đầu
        mesh.paint(0.98f)
        for (end in floatArrayOf(hull.nose, hull.rear)) {
            val center = at(0f, 40f, end)
            mesh.surface(12, 1, { center.cpy().also { it.z = 0f } }) { u, v -> center.cpy().lerp(hullPoint(u * 2 - 1, end), v) }
        }
    }

    /** Miếng dán trên vỏ xe. */
    protected fun patch(t0: Float, t1: Float, s0: Float, s1: Float, lift: Float, across: Int, along: Int) =
        mesh.surface(across, along, ::core, lift * shape.unit) { u, v -> hullPoint(lerp(t0, t1, u), lerp(s0, s1, v)) }

    /** Dãy [count] cửa sổ bên hông, vị trí ngang [t0]..[t1] trên vỏ xe. */
    protected fun sideWindows(side: Int, t0: Float, t1: Float, from: Float, to: Float, count: Int) {
        val step = (to - from) / count
        mesh.limb(MeshBuilder.BARE).solid("121A33")
        patch(side * (t0 - 0.03f), side * (t1 + 0.025f), from, to, 0.6f, 2, 2)
        for (i in 0 until count) {
            val start = from + step * i
            mesh.solid("2A5788")
            patch(side * t0, side * t1, start + 2.5f, start + step - 2.5f, 1.1f, 1, 1)
            mesh.solid("5FA6D8")
            patch(side * (t0 + 0.02f), side * (t1 - 0.02f), start + step * 0.45f, start + step * 0.75f, 1.5f, 1, 1)
        }
        mesh.limb(0)
    }

    private companion object {
        const val END_WIDTH = 0.5f
    }
}
