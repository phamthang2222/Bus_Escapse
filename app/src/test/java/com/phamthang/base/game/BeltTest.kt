package com.phamthang.base.game

import com.phamthang.base.domain.game.Belt
import com.phamthang.base.domain.game.BeltShape
import com.phamthang.base.domain.game.BusColor.CYAN
import com.phamthang.base.domain.game.BusColor.PINK
import com.phamthang.base.domain.game.BusColor.YELLOW
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class BeltTest {

    private fun forEachBelt(check: (String, Belt) -> Unit) {
        for (shape in BeltShape.entries) for (rows in 16..24 step 4) check("$shape $rows hàng", Belt(shape, rows))
    }

    private fun distance(a: Vec, b: Vec) = hypot(a.x - b.x, a.z - b.z)

    @Test
    fun `cua nam giua day va hai duong cho vao o hai ben doi xung`() = forEachBelt { name, belt ->
        val door = belt.edge(0, Belt.HALF_WIDTH)
        assertEquals(name, 0f, door.x, 0.05f)
        assertEquals(name, Belt.BOTTOM, door.z, 0.05f)
        assertEquals(name, belt.rows.toFloat(), belt.leftEntry + belt.rightEntry, 0.2f)
        assertTrue(name, belt.rightEntry > 0f && belt.rightEntry < belt.leftEntry)
    }

    @Test
    fun `hang cach deu nhau o moi hinh`() = forEachBelt { name, belt ->
        val steps = List(Belt.SAMPLES) { distance(belt.edge(it, 0f), belt.edge(it + 1, 0f)) }
        assertEquals(name, steps.average().toFloat(), steps.max(), 0.01f)
        assertEquals(name, steps.average().toFloat(), steps.min(), 0.01f)
    }

    @Test
    fun `bang nam gon giua hai duong cho va tren mep duong`() = forEachBelt { name, belt ->
        for (i in 0 until Belt.SAMPLES) {
            val edge = belt.edge(i, Belt.HALF_WIDTH)
            assertTrue("$name tại ${edge.x}, ${edge.z}", edge.x in -16.6f..16.6f && edge.z in -46f..Layout.ROAD_TOP)
        }
    }

    @Test
    fun `lan trong va lan ngoai deu len xe va deu duoc lap cho trong`() {
        val buses = listOf(BusSpec(YELLOW, BusSize.SMALL, 0f, 0f, 5f), BusSpec(PINK, BusSize.SMALL, 0f, 8f, 5f))
        // Cặp chẵn đứng làn trong, cặp lẻ đứng làn ngoài
        val engine = GameEngine(Level(buses, listOf(YELLOW, PINK, YELLOW, PINK, YELLOW, PINK), listOf(CYAN, CYAN), emptyList()))
        assertEquals(listOf(YELLOW, YELLOW, YELLOW), (0 until 6).filter { engine.slotLane(it) == 0 }.map { engine.ring[it]?.color })
        engine.tapBus(engine.buses[0])
        engine.tapBus(engine.buses[1])
        repeat(600) { engine.update(1f / 30f) }

        assertEquals(4, engine.passengersLeft)
        assertEquals(setOf(0, 1), engine.ring.indices.filter { engine.ring[it] != null }.map(engine::slotLane).toSet())
    }

    @Test
    fun `hai duong cho doi xung qua giua man hinh`() = forEachBelt { name, belt ->
        val left = Vec()
        val right = Vec()
        for (row in 0..12) for (lane in 0..1) {
            belt.placeInQueue(side = 0, row.toFloat(), lane, seat = 0, left)
            belt.placeInQueue(side = 1, row.toFloat(), lane, seat = 0, right)
            assertEquals("$name hàng $row", -left.x, right.x, 0.3f)
            assertEquals("$name hàng $row", left.z, right.z, 0.3f)
        }
    }
}
