package com.phamthang.base.game

import com.phamthang.base.domain.game.Bus
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusColor.CYAN
import com.phamthang.base.domain.game.BusColor.PINK
import com.phamthang.base.domain.game.BusColor.YELLOW
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.Fence
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.LoseReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun small(color: BusColor, x: Float, z: Float, angle: Float = 0f) =
        BusSpec(color, BusSize.SMALL, angle, x, z)

    private fun engine(buses: List<BusSpec>, ring: List<BusColor>, left: List<BusColor> = emptyList()) =
        GameEngine(Level(buses, ring, left, emptyList()))

    private fun pairs(count: Int, color: BusColor) = List(count) { color }

    private fun GameEngine.run(seconds: Float) = repeat((seconds * 30).toInt()) { update(1f / 30f) }

    private fun GameEngine.events(): List<GameEvent> = buildList { drainEvents { add(it) } }

    @Test
    fun `xe chi nhan khach cung mau`() {
        val engine = engine(listOf(small(YELLOW, 0f, 5f), small(PINK, 8f, 5f)), pairs(3, YELLOW) + pairs(3, PINK))
        engine.tapBus(engine.buses[0])
        engine.run(15f)

        assertEquals(BusState.GONE, engine.buses[0].state)
        assertEquals(6, engine.passengersLeft)
        assertEquals(3, engine.ring.count { it?.color == PINK })
        assertEquals(0, engine.ring.count { it?.color == YELLOW })
    }

    @Test
    fun `xe roi ben khi du khach`() {
        val buses = listOf(BusSpec(CYAN, BusSize.BIG, 0f, 0f, 6f), small(CYAN, 8f, 6f))
        val engine = engine(buses, pairs(8, CYAN))
        engine.tapBus(engine.buses[0])
        engine.run(15f)

        assertEquals(10, engine.buses[0].boarded)
        assertEquals(BusState.GONE, engine.buses[0].state)
        assertEquals(6, engine.passengersLeft)
    }

    @Test
    fun `khach cho ben ngoai vao lap cho trong`() {
        val engine = engine(listOf(small(YELLOW, 0f, 5f), small(PINK, 8f, 5f)), pairs(3, YELLOW), pairs(3, PINK))
        engine.run(12f)

        assertTrue((0..1).all { lane -> engine.queue(side = 0, lane).isEmpty() })
        assertEquals(3, engine.ring.count { it?.color == PINK })
    }

    @Test
    fun `dam xe khac thi mat luot va quay ve cho cu`() {
        val engine = engine(listOf(small(YELLOW, 0f, 20f), small(PINK, 0f, 8f)), pairs(3, YELLOW) + pairs(3, PINK))
        val bus = engine.buses[0]
        engine.tapBus(bus)
        engine.run(2f)

        assertEquals(1, engine.crashes)
        assertEquals(BusState.PARKED, bus.state)
        assertEquals(20f, bus.z, 0.001f)
        assertEquals(1, engine.events().count { it is GameEvent.Crashed })
        assertEquals(GameStatus.Playing, engine.status)
    }

    @Test
    fun `dam du 3 lan thi thua`() {
        val engine = engine(listOf(small(YELLOW, 0f, 20f), small(PINK, 0f, 8f)), pairs(3, YELLOW) + pairs(3, PINK))
        repeat(3) {
            assertEquals(GameStatus.Playing, engine.status)
            engine.tapBus(engine.buses[0])
            engine.run(2f)
        }
        assertEquals(GameStatus.Lost(LoseReason.TOO_MANY_CRASHES), engine.status)
    }

    @Test
    fun `thang khi het xe va het khach du da dam 2 lan`() {
        val engine = engine(listOf(small(YELLOW, 0f, 20f), small(PINK, 0f, 8f)), pairs(3, YELLOW) + pairs(3, PINK))
        repeat(2) {
            engine.tapBus(engine.buses[0])
            engine.run(2f)
        }
        engine.tapBus(engine.buses[1])
        engine.run(1f)
        engine.tapBus(engine.buses[0])
        engine.run(20f)

        assertEquals(0, engine.passengersLeft)
        assertEquals(GameStatus.Won, engine.status)
    }

    private fun fourPinkOneYellow() = engine(
        listOf(-12f, -6f, 0f, 6f).map { small(PINK, it, 5f) } + small(YELLOW, 12f, 5f),
        // Băng chuyền đầy khách vàng nên khách hồng không vào được
        pairs(36, YELLOW), pairs(12, PINK)
    )

    @Test
    fun `ben day ma khong ai len duoc xe thi thua`() {
        val engine = fourPinkOneYellow()
        engine.buses.take(4).forEach(engine::tapBus)
        engine.run(15f)

        assertEquals(GameStatus.Lost(LoseReason.DOCKS_STUCK), engine.status)
    }

    @Test
    fun `ben day thi xe khong ra duoc va khong tinh la dam`() {
        val engine = fourPinkOneYellow()
        engine.buses.forEach(engine::tapBus)

        assertEquals(BusState.PARKED, engine.buses[4].state)
        assertTrue(engine.events().any { it is GameEvent.DocksFull })
        assertEquals(0, engine.crashes)
    }

    @Test
    fun `mo them ben thi xe thu nam vao duoc`() {
        val engine = fourPinkOneYellow()
        engine.buses.take(4).forEach(engine::tapBus)
        assertTrue(engine.unlockDock(4))
        assertFalse(engine.unlockDock(4))
        engine.tapBus(engine.buses[4])
        engine.run(10f)

        assertEquals(6, engine.buses[4].boarded)
        assertEquals(GameStatus.Playing, engine.status)
    }

    @Test
    fun `xe o moi huong deu ra duoc ben`() {
        for (angle in listOf(0f, 45f, 90f, 180f, 225f, 270f, 315f)) {
            val engine = engine(listOf(small(PINK, 3f, 15f, angle)), pairs(1, YELLOW))
            val bus: Bus = engine.buses[0]
            engine.tapBus(bus)
            engine.run(6f)
            assertEquals("góc $angle", BusState.DOCKED, bus.state)
        }
    }

    @Test
    fun `khoa ben trong thi xe khong vao duoc`() {
        val engine = fourPinkOneYellow()
        for (index in 0..2) assertTrue(engine.lockDock(index))
        engine.buses.forEach(engine::tapBus)

        assertEquals(3, engine.buses[0].dock)
        assertEquals(1, engine.buses.count { it.state == BusState.ARRIVING })
        assertFalse(engine.lockDock(0))
    }

    @Test
    fun `khong khoa duoc ben dang co xe`() {
        val engine = fourPinkOneYellow()
        engine.tapBus(engine.buses[0])

        assertFalse(engine.lockDock(0))
        assertTrue(engine.isDockUnlocked(0))
    }

    @Test
    fun `khoa het ben thi game cho mo ben chu khong xu thua`() {
        val engine = fourPinkOneYellow()
        for (index in 0..3) engine.lockDock(index)
        engine.run(5f)

        assertEquals(GameStatus.Playing, engine.status)
    }

    /** Ba xe đứng cạnh nhau, đều hướng lên. */
    private fun threeBuses(
        first: BusSpec = small(YELLOW, -8f, 15f), second: BusSpec = small(PINK, 0f, 15f), third: BusSpec = small(CYAN, 8f, 15f),
        fences: List<Fence> = emptyList(), openDocks: Int = 4, lives: Int = 3
    ) = GameEngine(
        Level(
            listOf(first, second, third), pairs(3, YELLOW) + pairs(3, PINK) + pairs(3, CYAN), emptyList(), emptyList(),
            fences, openDocks, lives
        )
    )

    @Test
    fun `so ben mo san va so tim theo tung man`() {
        val engine = threeBuses(fences = listOf(Fence(90f, 0f, 8f)), openDocks = 2, lives = 1)
        assertEquals(listOf(0, 1), (0..6).filter(engine::isDockUnlocked))
        engine.tapBus(engine.buses[1])
        engine.run(2f)

        assertEquals(GameStatus.Lost(LoseReason.TOO_MANY_CRASHES), engine.status)
    }

    @Test
    fun `dam rao cung mat tim`() {
        val engine = threeBuses(fences = listOf(Fence(90f, 0f, 8f)))
        engine.tapBus(engine.buses[1])
        engine.run(2f)

        assertEquals(1, engine.crashes)
        assertEquals(BusState.PARKED, engine.buses[1].state)
        assertEquals(null, engine.events().filterIsInstance<GameEvent.Crashed>().single().other)
    }

    @Test
    fun `rao khoa mo khi xe co chia khoa roi bai`() {
        val fence = Fence(90f, 0f, 8f)
        val engine = threeBuses(third = small(CYAN, 8f, 15f).copy(hasKey = true), fences = listOf(fence))
        engine.tapBus(engine.buses[0])
        assertTrue(engine.isBlocked(engine.buses[1]))

        engine.tapBus(engine.buses[2])
        assertFalse(engine.isBlocked(engine.buses[1]))
        assertTrue(engine.events().contains(GameEvent.FenceOpened(fence)))
    }

    @Test
    fun `rao dem nguoc mo khi du so xe roi bai`() {
        val fence = Fence(90f, 0f, 8f, openAfter = 2)
        val engine = threeBuses(fences = listOf(fence))
        engine.tapBus(engine.buses[0])
        assertEquals(1, engine.countdown(fence))
        assertFalse(engine.isOpen(fence))

        engine.tapBus(engine.buses[2])
        assertTrue(engine.isOpen(fence))
        assertFalse(engine.isBlocked(engine.buses[1]))
    }

    @Test
    fun `xe dong bang chi chay duoc sau khi cho day du xe`() {
        val engine = threeBuses(second = small(PINK, 0f, 15f).copy(frozenFor = 1))
        val frozen = engine.buses[1]
        engine.tapBus(frozen)
        assertEquals(BusState.PARKED, frozen.state)
        assertEquals(0, engine.crashes)

        engine.tapBus(engine.buses[0])
        engine.run(15f)
        assertEquals(0, engine.iceLeft(frozen))
        assertTrue(engine.events().any { it is GameEvent.Thawed })
        engine.tapBus(frozen)
        assertEquals(BusState.ARRIVING, frozen.state)
    }

    @Test
    fun `xe giau mau hien mau khi duong truoc xe trong`() {
        val engine = threeBuses(first = small(YELLOW, 0f, 5f), second = small(PINK, 0f, 15f).copy(isHidden = true))
        assertTrue(engine.isColorHidden(engine.buses[1]))
        engine.tapBus(engine.buses[0])
        assertFalse(engine.isColorHidden(engine.buses[1]))
    }

    @Test
    fun `con ben trong nhung moi xe deu bi bang giu thi thua`() {
        val engine = threeBuses(
            second = small(PINK, 0f, 15f).copy(frozenFor = 3), third = small(CYAN, 8f, 15f).copy(frozenFor = 3)
        )
        engine.tapBus(engine.buses[0])
        engine.run(20f)

        assertEquals(GameStatus.Lost(LoseReason.DOCKS_STUCK), engine.status)
    }
}
