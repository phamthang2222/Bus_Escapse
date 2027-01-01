package com.phamthang.base.domain.game.intro

import com.phamthang.base.data.game.LevelJson
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.bus.BusColor.PINK
import com.phamthang.base.domain.game.bus.BusColor.YELLOW
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.level.Fence
import com.phamthang.base.domain.game.level.Level
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntroSubjectTest {

    private fun bus(x: Float, size: BusSize = BusSize.SMALL) = BusSpec(YELLOW, size, 0f, x, 5f)

    private fun engine(vararg buses: BusSpec, fences: List<Fence> = emptyList()) =
        GameEngine(Level(buses.toList(), List(4) { PINK }, emptyList(), emptyList(), fences))

    private fun GameEngine.busFor(intro: Intro) = (introSubject(intro) as? IntroSubject.OfBus)?.bus?.id

    @Test
    fun `tim dung xe cho tung loai va kem so ghe`() {
        val engine = engine(
            bus(-16f), bus(-10f, BusSize.MINI), bus(-2f, BusSize.TRUCK), bus(6f).copy(isSpinner = true),
            bus(11f).copy(link = 1), bus(16f).copy(link = 1)
        )
        assertEquals(1, engine.busFor(Intro.SMALL_BUS))
        assertEquals(4, engine.introSubject(Intro.SMALL_BUS)?.count)
        assertEquals(2, engine.busFor(Intro.TRUCK))
        assertEquals(30, engine.introSubject(Intro.TRUCK)?.count)
        assertEquals(3, engine.busFor(Intro.SPINNER))
        assertEquals(4, engine.busFor(Intro.LINKED))
        assertNull(engine.introSubject(Intro.HIDDEN_COLOR))
        assertNull(engine.introSubject(Intro.FROZEN))
    }

    @Test
    fun `bang lay xe sap tan nhat`() {
        val engine = engine(bus(-6f).copy(frozenFor = 7), bus(0f).copy(frozenFor = 4), bus(6f))
        assertEquals(1, engine.busFor(Intro.FROZEN))
        assertEquals(4, engine.introSubject(Intro.FROZEN)?.count)
    }

    @Test
    fun `rao mo roi thi khong gioi thieu nua`() {
        val key = bus(-6f).copy(hasKey = true)
        assertNull(engine(key).introSubject(Intro.KEY))

        val fences = listOf(Fence(90f, 6f, -2f), Fence(90f, 12f, -2f, openAfter = 1))
        val engine = engine(key, bus(0f).copy(hasKey = true), fences = fences)
        assertEquals(0, engine.busFor(Intro.KEY))
        assertEquals(1, engine.introSubject(Intro.COUNTDOWN_FENCE)?.count)

        engine.tapBus(engine.buses[0])
        assertNull(engine.introSubject(Intro.KEY))
        assertNull(engine.introSubject(Intro.COUNTDOWN_FENCE))
    }

    /** Qua 10 màn thì thứ nào cũng được giới thiệu, và màn 1 có xe 4 chỗ ngay từ đầu. */
    @Test
    fun `moi thu deu xuat hien trong cac man that`() {
        val levels = LevelJson.parse(File("src/main/assets/game/levels.json").readText())
        val firstLevels = Intro.entries.associateWith { intro ->
            levels.indexOfFirst { GameEngine(it).introSubject(intro) != null } + 1
        }
        assertEquals(1, firstLevels[Intro.SMALL_BUS])
        assertEquals(emptyList<Intro>(), firstLevels.filterValues { it == 0 }.keys.toList())
    }
}
