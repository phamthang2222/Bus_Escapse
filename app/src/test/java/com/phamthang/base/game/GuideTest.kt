package com.phamthang.base.game

import com.phamthang.base.domain.game.Box
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusColor.PINK
import com.phamthang.base.domain.game.BusColor.YELLOW
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.Level
import com.phamthang.base.ui.feature.game.scene.ScreenPoint
import com.phamthang.base.ui.feature.game.scene.convexHull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideTest {

    private fun small(color: BusColor, x: Float, z: Float, frozenFor: Int = 0) =
        BusSpec(color, BusSize.SMALL, 0f, x, z, frozenFor = frozenFor)

    private fun engine(vararg buses: BusSpec, ring: List<BusColor>) =
        GameEngine(Level(buses.toList(), ring, emptyList(), emptyList()))

    @Test
    fun `goi y xe co nhieu khach cung mau nhat`() {
        val engine = engine(small(YELLOW, 0f, 5f), small(PINK, 8f, 5f), ring = List(2) { YELLOW } + List(4) { PINK })
        assertEquals(PINK, engine.suggestedBus()?.color)
    }

    @Test
    fun `khong goi y xe bi chan hoac con dong bang`() {
        val blocked = engine(small(PINK, 0f, 14f), small(YELLOW, 0f, 5f), ring = List(6) { PINK })
        assertEquals(YELLOW, blocked.suggestedBus()?.color)
        assertNull(engine(small(YELLOW, 0f, 5f, frozenFor = 2), ring = List(6) { YELLOW }).suggestedBus())
    }

    @Test
    fun `bon goc cua hinh chu nhat xoay`() {
        val box = Box(x = 3f, z = 4f, angle = 0.7f, halfWidth = 1f, halfLength = 2f)
        val corners = box.corners()
        assertEquals(3.0, corners.map { it.x }.average(), 1e-4)
        assertEquals(4.0, corners.map { it.z }.average(), 1e-4)
        assertTrue(corners.all { box.contains(it.x, it.z, margin = 1e-3f) && !box.contains(it.x, it.z, margin = -1e-3f) })
    }

    @Test
    fun `da giac loi bo cac diem nam trong`() {
        val square = listOf(ScreenPoint(0f, 0f), ScreenPoint(4f, 0f), ScreenPoint(4f, 4f), ScreenPoint(0f, 4f))
        val hull = convexHull(square + ScreenPoint(2f, 2f) + ScreenPoint(2f, 0f) + ScreenPoint(4f, 4f))
        assertEquals(4, hull.size)
        assertEquals(square.toSet(), hull.toSet())
    }
}
