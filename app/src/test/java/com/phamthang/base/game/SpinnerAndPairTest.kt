package com.phamthang.base.game

import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusColor.CYAN
import com.phamthang.base.domain.game.BusColor.GREEN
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
import com.phamthang.base.repository.LevelJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Luật của xe đổi hướng và xe nối xích. */
class SpinnerAndPairTest {

    private fun small(color: BusColor, x: Float, z: Float, angle: Float = 0f) = BusSpec(color, BusSize.SMALL, angle, x, z)

    /** Khách trên băng không cùng màu với xe nào, nên xe vào bến thì đậu yên. */
    private fun engine(vararg buses: BusSpec, openDocks: Int = 4, fences: List<Fence> = emptyList()) =
        GameEngine(Level(buses.toList(), List(28) { GREEN }, emptyList(), emptyList(), fences, openDocks))

    private fun GameEngine.run(seconds: Float) = repeat((seconds * 30).toInt()) { update(1f / 30f) }

    private fun GameEngine.events(): List<GameEvent> = buildList { drainEvents { add(it) } }

    // region Xe đổi hướng

    /** Xe 0 quay mặt sang phải, bị xe 1 chắn; bên trái trống. Xe 2 và 3 đi lúc nào cũng được. */
    private fun spinnerEngine() = engine(
        small(PINK, 0f, 15f, 90f).copy(isSpinner = true), small(YELLOW, 7f, 15f, 180f),
        small(CYAN, -8f, 0f), small(CYAN, 0f, 0f)
    )

    @Test
    fun `xe doi huong quay 180 do khi xe khac roi bai`() {
        val engine = spinnerEngine()
        val spinner = engine.buses[0]
        assertTrue(engine.isBlocked(spinner))

        engine.tapBus(engine.buses[2])
        assertFalse(engine.isBlocked(spinner))
        engine.run(0.25f)
        assertTrue(spinner.isSpinning)
        assertTrue(spinner.lift > 0f)
        engine.run(1f)
        assertFalse(spinner.isSpinning)
        assertEquals(270f, spinner.angle, 0.01f)
        assertEquals(0f, spinner.lift, 0f)

        engine.tapBus(engine.buses[3])
        engine.run(1f)
        assertEquals(90f, spinner.angle, 0.01f)
        assertTrue(engine.isBlocked(spinner))
    }

    @Test
    fun `hai xe di lien tiep thi xe doi huong quay ve huong cu`() {
        val engine = spinnerEngine()
        engine.tapBus(engine.buses[2])
        engine.run(0.2f)
        engine.tapBus(engine.buses[3])
        engine.run(1f)

        assertEquals(90f, engine.buses[0].angle, 0.01f)
        assertTrue(engine.isBlocked(engine.buses[0]))
    }

    @Test
    fun `xe dang quay thi chua cham duoc, quay xong thi chay theo huong moi`() {
        val engine = spinnerEngine()
        val spinner = engine.buses[0]
        engine.tapBus(engine.buses[2])
        engine.tapBus(spinner)
        assertEquals(BusState.PARKED, spinner.state)

        engine.run(1f)
        engine.tapBus(spinner)
        engine.run(0.2f)
        assertTrue(spinner.x < 0f)
        engine.run(5f)
        assertEquals(BusState.DOCKED, spinner.state)
        assertEquals(0, engine.crashes)
    }

    @Test
    fun `xe dang nay lai sau cu dam thi cho nay xong moi quay`() {
        val engine = spinnerEngine()
        val spinner = engine.buses[0]
        engine.tapBus(spinner)
        engine.tapBus(engine.buses[2])
        engine.run(0.1f)
        assertFalse(spinner.isSpinning)
        assertTrue(engine.isBlocked(spinner))

        engine.run(2f)
        assertEquals(1, engine.crashes)
        assertEquals(0f, spinner.x, 0.001f)
        assertEquals(270f, spinner.angle, 0.01f)
        assertFalse(engine.isBlocked(spinner))
    }

    @Test
    fun `cap xe noi xich roi bai chi lam xe doi huong quay mot lan`() {
        val engine = engine(
            small(PINK, 0f, 15f, 90f).copy(isSpinner = true),
            small(CYAN, -8f, 0f).copy(link = 1), small(YELLOW, 0f, 0f).copy(link = 1)
        )
        engine.tapBus(engine.buses[1])
        engine.run(1f)
        assertEquals(270f, engine.buses[0].angle, 0.01f)
    }

    // endregion

    // region Xe nối xích

    /** Xe 0 và 1 nối xích. Xe 2 chắn trước mặt xe 1. */
    private fun pairEngine(openDocks: Int = 4, fences: List<Fence> = emptyList()) = engine(
        small(PINK, -6f, 15f).copy(link = 1), small(YELLOW, 0f, 15f).copy(link = 1), small(CYAN, 0f, 5f),
        openDocks = openDocks, fences = fences
    )

    @Test
    fun `cham mot xe thi ca cap cung ra ben`() {
        val engine = pairEngine()
        val (first, second, blocker) = engine.buses
        assertSame(second, engine.partnerOf(first))
        assertSame(first, engine.partnerOf(second))
        assertNull(engine.partnerOf(blocker))

        engine.tapBus(blocker)
        engine.tapBus(second)
        assertNull(engine.partnerOf(first))
        engine.run(8f)
        assertEquals(BusState.DOCKED, first.state)
        assertEquals(BusState.DOCKED, second.state)
        assertEquals(setOf(1, 2), setOf(first.dock, second.dock))
        assertEquals(0, engine.crashes)
    }

    @Test
    fun `mot xe bi chan thi ca cap o lai va chi mat mot tim`() {
        for (tapped in 0..1) {
            val engine = pairEngine()
            assertTrue(engine.isBlocked(engine.buses[0]))
            assertTrue(engine.isBlocked(engine.buses[1]))
            engine.tapBus(engine.buses[tapped])
            engine.tapBus(engine.buses[1 - tapped])
            engine.run(2f)

            assertEquals(1, engine.crashes)
            assertSame(engine.buses[1], engine.events().filterIsInstance<GameEvent.Crashed>().single().bus)
            assertEquals(listOf(BusState.PARKED, BusState.PARKED), engine.buses.take(2).map { it.state })
        }
    }

    @Test
    fun `con mot o trong thi cap xe chua di va khong mat tim`() {
        val engine = pairEngine(openDocks = 2)
        engine.stuckDelay = 5f
        engine.tapBus(engine.buses[2])
        engine.run(4f)
        engine.drainEvents { }
        engine.tapBus(engine.buses[0])

        assertEquals(BusState.PARKED, engine.buses[0].state)
        assertEquals(1, engine.events().count { it is GameEvent.DocksFull })
        assertEquals(0, engine.crashes)
        assertTrue(engine.isStuck())
        engine.run(5f)
        assertEquals(GameStatus.Lost(LoseReason.DOCKS_STUCK), engine.status)
    }

    @Test
    fun `mo them o khi chi con cap xe thi choi tiep duoc`() {
        val engine = pairEngine(openDocks = 2)
        engine.stuckDelay = 5f
        engine.tapBus(engine.buses[2])
        engine.run(4f)
        engine.unlockDock(2)
        assertFalse(engine.isStuck())
        engine.tapBus(engine.buses[0])
        assertEquals(listOf(BusState.ARRIVING, BusState.ARRIVING), engine.buses.take(2).map { it.state })
    }

    @Test
    fun `cap xe roi bai tinh la hai xe voi rao dem nguoc`() {
        val fence = Fence(90f, 10f, 20f, openAfter = 3)
        val engine = pairEngine(fences = listOf(fence))
        engine.tapBus(engine.buses[2])
        assertEquals(2, engine.countdown(fence))
        engine.tapBus(engine.buses[0])
        assertTrue(engine.isOpen(fence))
    }

    // endregion

    @Test
    fun `doc xe doi huong va xe noi xich tu file man choi`() {
        val json = """[{"difficulty": 1, "docks": 4, "lives": 3, "belt": "OVAL 20", "buses": ["PS 90 0 15 spin", "CB 0 -6 10 =2", "YS 0 5 10 ?"],
            "fences": [], "ring": "P6", "left": "", "right": ""}]"""
        val (spinner, linked, hidden) = LevelJson.parse(json).single().buses
        assertTrue(spinner.isSpinner)
        assertEquals(0, spinner.link)
        assertEquals(2, linked.link)
        assertFalse(linked.isSpinner)
        assertEquals(BusSpec(YELLOW, BusSize.SMALL, 0f, 5f, 10f, isHidden = true), hidden)
    }
}
