package com.phamthang.base.game

import app.cash.turbine.test
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.ui.feature.game.scene.SlotController
import com.phamthang.base.ui.feature.game.scene.SlotEvent
import com.phamthang.base.ui.feature.game.scene.SlotListener
import com.phamthang.base.ui.feature.game.scene.SlotState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotControllerTest {
    private val slots = SlotController()
    private val engine = GameEngine(TestLevels.all[0])

    /** Một khung hình của sân chơi, không tính phần vẽ. */
    private fun frame() {
        slots.runCommands(engine)
        engine.drainEvents(slots::onGameEvent)
    }

    @Test
    fun `mo va khoa o thi bao ve dung thu tu`() = runTest {
        slots.events.test {
            slots.onLevelLoaded(engine)
            slots.unlockSlot(5)
            slots.lockSlot(0)
            frame()

            assertEquals(SlotEvent.LevelStarted, awaitItem())
            assertEquals(SlotEvent.Unlocked(5), awaitItem())
            assertEquals(SlotEvent.Locked(0), awaitItem())
        }
        assertTrue(slots.getSlot(5).isUnlocked)
        assertFalse(slots.getSlot(0).isUnlocked)
    }

    @Test
    fun `lenh goi truoc khi san choi san sang van duoc thuc hien`() {
        slots.unlockAllSlots()
        slots.onLevelLoaded(engine)
        frame()
        assertTrue((0 until slots.slotCount).all { slots.getSlot(it).isUnlocked })
    }

    @Test
    fun `khoa o dang co xe thi bo qua va khong bao`() = runTest {
        engine.tapBus(engine.buses.first { !engine.isBlocked(it) })
        frame()
        slots.events.test {
            slots.lockSlot(0)
            frame()
            expectNoEvents()
        }
        assertTrue(slots.getSlot(0).hasBus)
        assertTrue(slots.getSlot(0).isUnlocked)
    }

    @Test
    fun `an hien icon ads tung o hoac tat ca`() {
        slots.setShowIconAds(4, false)
        assertFalse(slots.isShowIconAds(4))
        assertTrue(slots.isShowIconAds(5))
        slots.setShowIconAdsForAll(false)
        assertTrue((0 until slots.slotCount).none(slots::isShowIconAds))
    }

    @Test
    fun `man co Truck thi co 5 o thuong va mot o lon luon mo`() = runTest {
        val truckLevel = GameEngine(TestLevels.all.first { it.hasTruck })
        assertEquals(7, slots.slotCount)
        slots.onLevelLoaded(truckLevel)
        assertEquals(6, slots.slotCount)
        assertEquals(listOf(5), (0 until slots.slotCount).filter(slots::isTruckSlot))
        assertTrue(slots.getSlot(5).isUnlocked)

        slots.events.test {
            assertEquals(SlotEvent.LevelStarted, awaitItem())
            slots.lockSlot(5)
            slots.unlockSlot(6)
            slots.runCommands(truckLevel)
            truckLevel.drainEvents(slots::onGameEvent)
            expectNoEvents()
        }
        assertTrue(slots.getSlot(5).isUnlocked)

        slots.onLevelLoaded(engine)
        assertEquals(7, slots.slotCount)
        assertTrue((0 until 7).none(slots::isTruckSlot))
    }

    @Test
    fun `listener nhan dung su kien`() {
        val calls = ArrayList<String>()
        slots.listener = object : SlotListener {
            override fun onLevelStarted() { calls += "start" }
            override fun onSlotClick(slot: SlotState) { calls += "click ${slot.index} ${slot.isUnlocked}" }
            override fun onSlotUnlocked(index: Int) { calls += "unlock $index" }
            override fun onSlotLocked(index: Int) { calls += "lock $index" }
        }
        listOf(SlotEvent.LevelStarted, SlotEvent.Clicked(slots.getSlot(4)), SlotEvent.Unlocked(4), SlotEvent.Locked(1))
            .forEach(slots::dispatch)
        assertEquals(listOf("start", "click 4 false", "unlock 4", "lock 1"), calls)
    }
}
