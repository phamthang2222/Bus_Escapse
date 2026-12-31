package com.phamthang.base.domain.game.skill

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusColor.CYAN
import com.phamthang.base.domain.game.bus.BusColor.PINK
import com.phamthang.base.domain.game.bus.BusColor.YELLOW
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.levelgen.TestLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillTest {

    private fun small(color: BusColor, x: Float) = BusSpec(color, BusSize.SMALL, 0f, x, 5f)

    private fun mini(color: BusColor, x: Float) = BusSpec(color, BusSize.MINI, 0f, x, 5f)

    private fun big(color: BusColor, x: Float) = BusSpec(color, BusSize.BIG, 0f, x, 6f)

    private fun pairs(count: Int, color: BusColor) = List(count) { color }

    private fun engine(
        buses: List<BusSpec>, ring: List<BusColor>, left: List<BusColor> = emptyList(), docks: Int = 4
    ) = GameEngine(Level(buses, ring, left, emptyList(), openDocks = docks, beltRows = 8))

    private fun GameEngine.run(seconds: Float) = repeat((seconds * 30).toInt()) { update(1f / 30f) }

    private fun GameEngine.runUntil(limit: Float = 20f, done: () -> Boolean) {
        repeat((limit * 30).toInt()) { if (done()) return else update(1f / 30f) }
        assertTrue("Chờ quá $limit giây", done())
    }

    private fun GameEngine.events(): List<GameEvent> = buildList { drainEvents { add(it) } }

    /** Băng chuyền đầy khách vàng, hai ô bến đều bị xe khác màu chiếm: không còn nước đi. */
    private fun stuckEngine() = engine(
        buses = listOf(small(PINK, -8f), small(CYAN, 0f), big(YELLOW, 8f), big(YELLOW, 14f), big(YELLOW, -14f), mini(YELLOW, -4f)),
        ring = pairs(16, YELLOW), left = pairs(1, YELLOW) + pairs(3, PINK) + pairs(3, CYAN), docks = 2
    ).apply {
        stuckDelay = 100f
        tapBus(buses[0])
        tapBus(buses[1])
        runUntil { isStuck() }
        events()
    }

    private fun GameEngine.waitingBus(): Bus {
        assertNull(useSkill(Skill.TOW_TRUCK))
        runUntil { buses.any { it.state == BusState.WAITING } }
        return buses.first { it.state == BusState.WAITING }
    }

    // region Chung

    @Test
    fun `chua co xe o ben thi CLEAR va Tow Truck khong dung duoc`() {
        val engine = engine(listOf(small(YELLOW, 0f)), pairs(3, YELLOW))
        assertEquals(SkillError.NO_DOCKED_BUS, engine.useSkill(Skill.CLEAR))
        assertEquals(SkillError.NO_DOCKED_BUS, engine.useSkill(Skill.TOW_TRUCK))
        assertTrue(engine.events().isEmpty())
    }

    @Test
    fun `het van thi khong dung duoc skill nao`() {
        val engine = stuckEngine().apply { stuckDelay = 0.1f }
        engine.runUntil { engine.status != GameStatus.Playing }
        for (skill in Skill.entries) assertEquals(SkillError.GAME_ENDED, engine.useSkill(skill))
    }

    @Test
    fun `stuckDelay keo dai thoi gian cho truoc khi thua`() {
        val engine = stuckEngine().apply { stuckDelay = 6f }
        engine.run(4f)
        assertEquals(GameStatus.Playing, engine.status)
        assertTrue(engine.isAlmostLost)
        engine.run(4f)
        assertEquals(GameStatus.Lost(LoseReason.DOCKS_STUCK), engine.status)
        assertFalse(engine.isAlmostLost)
    }

    // endregion

    // region REFRESH

    @Test
    fun `REFRESH luc ket thi co xe day khach va roi ben`() {
        val engine = stuckEngine()
        assertNull(engine.useSkill(Skill.REFRESH))
        engine.runUntil { engine.buses.any { it.state == BusState.GONE } }
    }

    @Test
    fun `REFRESH giu nguyen so ghe va so khach tung mau`() {
        val engine = stuckEngine()
        fun seats() = BusColor.entries.map { color -> engine.buses.sumOf { if (it.color == color) it.freeSeats else 0 } }
        fun passengers() = BusColor.entries.map { color ->
            val waiting = (0..1).sumOf { side -> (0..1).sumOf { lane -> engine.queue(side, lane).count { it == color } } }
            (engine.ring.count { it?.color == color } + waiting) * Layout.PAIR_SIZE
        }
        val before = passengers()
        engine.useSkill(Skill.REFRESH)
        assertEquals(before, passengers())
        assertEquals(before, seats())
    }

    @Test
    fun `REFRESH hoan mau hai xe cung co theo khach trong vong`() {
        // Xe hồng đã đậu, khách vàng đang trên băng, xe vàng cùng cỡ còn trong bãi
        val engine = engine(listOf(small(PINK, 0f), small(YELLOW, 8f)), pairs(3, YELLOW) + pairs(13, CYAN), pairs(3, PINK))
        engine.tapBus(engine.buses[0])
        engine.runUntil { engine.buses[0].state == BusState.DOCKED }
        assertNull(engine.useSkill(Skill.REFRESH))

        assertEquals(YELLOW, engine.buses[0].color)
        assertEquals(PINK, engine.buses[1].color)
        assertEquals(engine.buses, engine.events().filterIsInstance<GameEvent.Refreshed>().single().buses.sortedBy { it.id })
    }

    @Test
    fun `REFRESH khong doi mau xe da co khach`() {
        val engine = engine(
            listOf(small(YELLOW, 0f), small(PINK, 8f)), pairs(1, YELLOW) + pairs(15, CYAN), pairs(2, YELLOW) + pairs(3, PINK)
        )
        engine.tapBus(engine.buses[0])
        engine.runUntil { engine.buses[0].boarded == 2 }
        engine.useSkill(Skill.REFRESH)
        assertEquals(YELLOW, engine.buses[0].color)
    }

    @Test
    fun `REFRESH khong con gi de doi thi bao ly do`() {
        val engine = engine(listOf(small(YELLOW, 0f)), pairs(3, YELLOW))
        assertEquals(SkillError.NOTHING_TO_REFRESH, engine.useSkill(Skill.REFRESH))
    }

    // endregion

    // region CLEAR

    @Test
    fun `CLEAR lay khach trong duong cho de lap day moi xe dang dau`() {
        val engine = stuckEngine()
        val before = engine.passengersLeft
        assertNull(engine.useSkill(Skill.CLEAR))
        engine.runUntil { engine.buses.take(2).all { it.state == BusState.GONE } }

        assertEquals(before - 12, engine.passengersLeft)
        assertEquals(2, engine.events().count { it is GameEvent.BusFilled })
    }

    // endregion

    // region Tow Truck

    @Test
    fun `Tow Truck keo xe ra o cho va tra lai o ben trong`() {
        val engine = stuckEngine()
        val bus = engine.waitingBus()

        assertEquals(1, (0 until 2).count { engine.busAt(it) == null })
        assertEquals(engine.towTruck.noseX, bus.x - bus.size.length / 2, 0.01f)
        assertEquals(Layout.DOCK_Z, bus.z, 0.01f)
        assertFalse(engine.towTruck.isVisible)
        assertEquals(SkillError.WAITING_SLOT_BUSY, engine.useSkill(Skill.TOW_TRUCK))
        // Đã có ô trống nên không còn kẹt
        assertFalse(engine.isStuck())
    }

    @Test
    fun `Tow Truck chon xe co it khach cung mau tren bang nhat`() {
        val engine = engine(
            listOf(big(YELLOW, -8f), small(PINK, 0f), big(YELLOW, 8f)), pairs(9, YELLOW) + pairs(1, PINK), pairs(2, PINK) + pairs(1, YELLOW)
        )
        engine.tapBus(engine.buses[0])
        engine.tapBus(engine.buses[1])
        engine.runUntil { engine.buses[1].state == BusState.DOCKED && engine.buses[0].state == BusState.DOCKED }
        engine.useSkill(Skill.TOW_TRUCK)
        assertEquals(engine.buses[1], engine.towTruck.bus)
    }

    @Test
    fun `Tow Truck keo dung xe nguoi choi chon va bao luc o trong`() {
        val engine = stuckEngine()
        val chosen = engine.busesWithSeats().last()
        val dock = chosen.dock
        assertNull(engine.towBus(chosen))
        assertEquals(chosen, engine.towTruck.bus)
        engine.runUntil { chosen.state == BusState.WAITING }

        assertNull(engine.busAt(dock))
        assertEquals(listOf(GameEvent.TowedOut(chosen, dock)), engine.events().filterIsInstance<GameEvent.TowedOut>())
    }

    @Test
    fun `khong keo xe chua o ben`() {
        val engine = stuckEngine()
        assertEquals(SkillError.BUS_NOT_TOWABLE, engine.towBus(engine.buses[2]))
        assertNull(engine.towTruck.bus)
    }

    @Test
    fun `xe o cho khong don khach va giu nguyen khach da len`() {
        val engine = engine(
            listOf(small(YELLOW, 0f), small(PINK, 8f)), pairs(1, YELLOW) + pairs(3, PINK), pairs(2, YELLOW)
        )
        engine.tapBus(engine.buses[0])
        engine.runUntil { engine.buses[0].boarded > 0 }
        val bus = engine.waitingBus()
        val boarded = bus.boarded
        engine.run(6f)
        assertEquals(boarded, bus.boarded)
        assertEquals(BusState.WAITING, bus.state)
    }

    @Test
    fun `cham xe o cho thi xe ve ben va bao da ve`() {
        val engine = stuckEngine()
        val bus = engine.waitingBus()
        engine.events()
        engine.tapBus(bus)
        engine.runUntil { bus.state == BusState.DOCKED }

        assertEquals(bus, engine.busAt(bus.dock))
        assertNull(engine.towTruck.bus)
        assertEquals(1, engine.events().count { it is GameEvent.TowedBusReturned })
    }

    @Test
    fun `het o ben thi xe o cho dung yen`() {
        val engine = stuckEngine()
        val bus = engine.waitingBus()
        engine.tapBus(engine.buses[2])
        engine.events()
        engine.tapBus(bus)

        assertEquals(BusState.WAITING, bus.state)
        assertTrue(engine.events().single() is GameEvent.DocksFull)
    }

    @Test
    fun `chua dua xe o cho ve thi chua thang, dua ve thi thang`() {
        val engine = engine(listOf(small(YELLOW, 0f), small(PINK, 8f)), pairs(3, PINK), pairs(3, YELLOW))
        engine.tapBus(engine.buses[0])
        engine.runUntil { engine.buses[0].state == BusState.DOCKED }
        val bus = engine.waitingBus()
        engine.tapBus(engine.buses[1])
        engine.runUntil { engine.buses[1].state == BusState.GONE }
        engine.run(3f)
        assertEquals(GameStatus.Playing, engine.status)

        engine.tapBus(bus)
        engine.runUntil { engine.status == GameStatus.Won }
    }

    @Test
    fun `xe tu bai cho xe keo di qua roi moi vao lan duong`() {
        val engine = stuckEngine()
        engine.useSkill(Skill.TOW_TRUCK)
        engine.runUntil { engine.towTruck.isVisible && (0 until 2).any { engine.busAt(it) == null } }
        val other = engine.buses[3]
        engine.tapBus(other)
        engine.runUntil {
            val zone = engine.towTruck.laneZone()
            assertFalse(zone != null && zone.overlaps(other.box()))
            other.state == BusState.DOCKED
        }
    }

    @Test
    fun `o cho bam theo mep man hinh nhung khong de len o ben cuoi`() {
        val engine = stuckEngine()
        engine.towTruck.rightEdge = 27f
        val bus = engine.waitingBus()
        assertEquals(23.3f, bus.x - bus.size.length / 2, 0.01f)
        engine.towTruck.rightEdge = 18f
        engine.run(0.1f)
        assertEquals(17f, bus.x - bus.size.length / 2, 0.01f)
    }

    // endregion

    // region Truck

    private fun truckEngine(vararg others: BusSpec) = engine(
        listOf(BusSpec(YELLOW, BusSize.TRUCK, 0f, 0f, 8f)) + others, pairs(4, YELLOW), pairs(11, YELLOW) + pairs(3, PINK)
    )

    @Test
    fun `Tow Truck khong keo Truck va bao ly do`() {
        val engine = truckEngine()
        engine.tapBus(engine.buses[0])
        engine.runUntil { engine.buses[0].state == BusState.DOCKED }
        assertEquals(SkillError.ONLY_TRUCK_DOCKED, engine.useSkill(Skill.TOW_TRUCK))
        assertNull(engine.towTruck.bus)
    }

    @Test
    fun `Tow Truck bo qua Truck va keo xe thuong`() {
        val engine = truckEngine(small(PINK, 9f))
        engine.buses.forEach(engine::tapBus)
        engine.runUntil { engine.buses.all { it.state == BusState.DOCKED } }
        assertEquals(SkillError.BUS_NOT_TOWABLE, engine.towBus(engine.buses[0]))
        assertNull(engine.useSkill(Skill.TOW_TRUCK))
        assertEquals(engine.buses[1], engine.towTruck.bus)
    }

    @Test
    fun `CLEAR lap day ca Truck`() {
        val engine = truckEngine()
        val truck = engine.buses[0]
        engine.tapBus(truck)
        engine.runUntil { truck.state == BusState.DOCKED }
        assertNull(engine.useSkill(Skill.CLEAR))
        engine.runUntil { truck.state == BusState.GONE }
        assertEquals(30, truck.boarded)
    }

    // endregion

    /** Chơi bừa mọi độ khó và dùng skill ở lúc bất kỳ: ván nào cũng phải kết thúc, số khách không lệch. */
    @Test
    fun `dung skill bat ky luc nao cung khong treo van`() {
        val random = kotlin.random.Random(7)
        for (number in TestLevels.all.indices) {
            val engine = GameEngine(TestLevels.all[number])
            val total = engine.passengersLeft
            var seconds = 0f
            while (engine.status == GameStatus.Playing && seconds < 400f) {
                if (random.nextInt(8) == 0) engine.useSkill(Skill.entries.random(random))
                val ready = engine.buses.filter {
                    it.state == BusState.WAITING || (it.state == BusState.PARKED && engine.iceLeft(it) == 0 && !engine.isBlocked(it))
                }
                ready.randomOrNull(random)?.let(engine::tapBus)
                engine.run(0.7f)
                seconds += 0.7f
                assertEquals(total - engine.passengersLeft, engine.buses.sumOf { it.boarded })
            }
            assertTrue("Màn ${number + 1} bị treo", engine.status != GameStatus.Playing)
        }
    }
}
