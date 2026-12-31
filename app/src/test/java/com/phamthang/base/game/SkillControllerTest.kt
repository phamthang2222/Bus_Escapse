package com.phamthang.base.game

import app.cash.turbine.test
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.Skill
import com.phamthang.base.domain.game.SkillError
import com.phamthang.base.ui.feature.game.scene.SkillController
import com.phamthang.base.ui.feature.game.scene.SkillEvent
import com.phamthang.base.ui.feature.game.scene.SkillListener
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkillControllerTest {
    private val skills = SkillController()
    private val engine = GameEngine(TestLevels.all[0])

    /** Một khung hình của sân chơi, không tính phần vẽ. */
    private fun frame() {
        skills.runCommands(engine)
        engine.update(1f / 30f)
        engine.drainEvents(skills::onGameEvent)
    }

    private fun dockOneBus() {
        val bus = engine.buses.first { !engine.isBlocked(it) }
        engine.tapBus(bus)
        while (bus.state != BusState.DOCKED) frame()
    }

    @Test
    fun `bam nut chi bao ve chu chua dung skill`() = runTest {
        dockOneBus()
        skills.events.test {
            skills.click(Skill.TOW_TRUCK)
            frame()
            assertEquals(SkillEvent.Clicked(Skill.TOW_TRUCK), awaitItem())
        }
        assertNull(engine.towTruck.bus)
    }

    @Test
    fun `skill khong dung duoc thi bao ly do`() = runTest {
        skills.events.test {
            skills.click(Skill.CLEAR)
            skills.useSkill(Skill.TOW_TRUCK)
            frame()
            assertEquals(SkillEvent.Rejected(Skill.CLEAR, SkillError.NO_DOCKED_BUS), awaitItem())
            assertEquals(SkillEvent.Rejected(Skill.TOW_TRUCK, SkillError.NO_DOCKED_BUS), awaitItem())
        }
    }

    @Test
    fun `keo xe da chon roi dua ve thi bao du su kien`() = runTest {
        dockOneBus()
        skills.events.test {
            val bus = engine.busesWithSeats().single()
            skills.towBus(bus.id)
            frame()
            assertEquals(SkillEvent.Used(Skill.TOW_TRUCK), awaitItem())
            assertEquals(bus, engine.towTruck.bus)

            while (bus.state != BusState.WAITING) frame()
            assertEquals(SkillEvent.BusTowedOut, awaitItem())
            engine.tapBus(bus)
            while (bus.state != BusState.DOCKED) frame()
            assertEquals(SkillEvent.TowedBusReturned, awaitItem())
        }
    }

    @Test
    fun `sang man moi thi bo lenh cu`() = runTest {
        skills.events.test {
            skills.click(Skill.REFRESH)
            skills.onLevelLoaded()
            frame()
            expectNoEvents()
        }
    }

    @Test
    fun `listener nhan dung su kien`() {
        val calls = ArrayList<String>()
        skills.listener = object : SkillListener {
            override fun onSkillClick(skill: Skill) { calls += "click $skill" }
            override fun onSkillUsed(skill: Skill) { calls += "used $skill" }
            override fun onSkillRejected(skill: Skill, error: SkillError) { calls += "rejected $skill $error" }
            override fun onBusTowedOut() { calls += "towed out" }
            override fun onTowedBusReturned() { calls += "returned" }
        }
        listOf(
            SkillEvent.Clicked(Skill.CLEAR), SkillEvent.Used(Skill.REFRESH),
            SkillEvent.Rejected(Skill.TOW_TRUCK, SkillError.WAITING_SLOT_BUSY), SkillEvent.BusTowedOut, SkillEvent.TowedBusReturned
        ).forEach(skills::dispatch)
        assertEquals(listOf("click CLEAR", "used REFRESH", "rejected TOW_TRUCK WAITING_SLOT_BUSY", "towed out", "returned"), calls)
    }
}
