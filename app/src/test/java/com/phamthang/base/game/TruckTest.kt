package com.phamthang.base.game

import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusColor.CYAN
import com.phamthang.base.domain.game.BusColor.PINK
import com.phamthang.base.domain.game.BusColor.YELLOW
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.LoseReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Luật của Truck và ô lớn. */
class TruckTest {

    private fun truck(color: BusColor, x: Float) = BusSpec(color, BusSize.TRUCK, 0f, x, 8f)

    private fun small(color: BusColor, x: Float) = BusSpec(color, BusSize.SMALL, 0f, x, 5f)

    private fun pairs(count: Int, color: BusColor) = List(count) { color }

    private fun engine(vararg buses: BusSpec, ring: List<BusColor>, left: List<BusColor> = emptyList(), openDocks: Int = 4) =
        GameEngine(Level(buses.toList(), ring, left, emptyList(), openDocks = openDocks))

    private fun GameEngine.run(seconds: Float) = repeat((seconds * 30).toInt()) { update(1f / 30f) }

    private fun GameEngine.events(): List<GameEvent> = buildList { drainEvents { add(it) } }

    @Test
    fun `man co Truck co 5 o thuong va o lon mo san`() {
        val engine = engine(truck(YELLOW, 0f), ring = pairs(15, YELLOW), openDocks = 2)
        assertEquals(6, engine.dockCount)
        assertEquals(listOf(0, 1, Layout.TRUCK_DOCK), (0 until 6).filter(engine::isDockUnlocked))
        assertFalse(engine.lockDock(Layout.TRUCK_DOCK))
        assertFalse(engine.unlockDock(6))
    }

    @Test
    fun `man khong co Truck van 7 o nhu cu`() {
        val engine = engine(small(YELLOW, 0f), ring = pairs(3, YELLOW))
        assertEquals(7, engine.dockCount)
        assertTrue((0 until 7).none(engine::isTruckDock))
    }

    @Test
    fun `Truck do o lon, don du 30 khach roi di`() {
        val engine = engine(truck(YELLOW, 0f), ring = pairs(15, YELLOW))
        val truck = engine.buses[0]
        engine.tapBus(truck)
        assertEquals(Layout.TRUCK_DOCK, truck.dock)
        engine.run(20f)
        assertEquals(30, truck.boarded)
        assertEquals(GameStatus.Won, engine.status)
    }

    @Test
    fun `xe thuong khong vao o lon du o thuong da day`() {
        val engine = engine(
            truck(YELLOW, 0f), small(PINK, 8f), small(PINK, -8f), ring = pairs(15, YELLOW), left = pairs(6, PINK), openDocks = 1
        )
        engine.tapBus(engine.buses[1])
        engine.events()
        engine.tapBus(engine.buses[2])
        assertEquals(BusState.PARKED, engine.buses[2].state)
        assertTrue(engine.events().single() is GameEvent.DocksFull)

        engine.tapBus(engine.buses[0])
        assertEquals(BusState.ARRIVING, engine.buses[0].state)
    }

    @Test
    fun `Truck thu hai cho chiec dau roi o lon`() {
        val engine = engine(truck(YELLOW, -6f), truck(CYAN, 6f), ring = pairs(15, YELLOW) + pairs(15, CYAN))
        val (first, second) = engine.buses
        engine.tapBus(first)
        engine.tapBus(second)
        assertEquals(BusState.PARKED, second.state)

        engine.run(20f)
        assertEquals(BusState.GONE, first.state)
        engine.tapBus(second)
        engine.run(20f)
        assertEquals(GameStatus.Won, engine.status)
    }

    @Test
    fun `o lon ban va khong ai len duoc xe thi thua du o thuong con trong`() {
        // Băng đầy khách xanh nên khách vàng không vào được
        val engine = engine(truck(YELLOW, -6f), truck(CYAN, 6f), ring = pairs(36, CYAN), left = pairs(15, YELLOW))
        engine.tapBus(engine.buses[0])
        engine.run(10f)
        assertEquals(GameStatus.Lost(LoseReason.DOCKS_STUCK), engine.status)
    }

    @Test
    fun `Truck rong hon nen vuong xe dung sat ben`() {
        // Cách giữa đường chạy 4 đơn vị: xe thường lọt qua, Truck thì không
        fun blockedBy(size: BusSize) = engine(
            BusSpec(YELLOW, size, 0f, 0f, 25f), small(PINK, 4f), ring = pairs(3, PINK)
        ).let { it.isBlocked(it.buses[0]) }
        assertFalse(blockedBy(BusSize.BIG))
        assertTrue(blockedBy(BusSize.TRUCK))
    }
}
