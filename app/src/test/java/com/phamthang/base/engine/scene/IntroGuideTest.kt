package com.phamthang.base.engine.scene

import app.cash.turbine.test
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.bus.BusColor.YELLOW
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.level.Fence
import com.phamthang.base.domain.game.level.Level
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IntroGuideTest {
    private val anchor = ScreenPoint(10f, 20f)
    private val guide = IntroGuide().apply { pending = Intro.entries }

    private fun engine(vararg buses: BusSpec, fences: List<Fence> = emptyList()) =
        GameEngine(Level(buses.toList(), List(4) { YELLOW }, emptyList(), emptyList(), fences))

    private val truck = BusSpec(YELLOW, BusSize.TRUCK, 0f, 0f, 5f)
    private val spinner = BusSpec(YELLOW, BusSize.SMALL, 0f, 10f, 5f, isSpinner = true)

    private fun update(engine: GameEngine, dt: Float = 1f, isAllowed: Boolean = true) =
        guide.update(engine, dt, isAllowed) { anchor }

    @Test
    fun `gioi thieu lan luot, cham xe thi qua thu tiep theo`() = runTest {
        val engine = engine(spinner, truck)
        guide.finished.test {
            update(engine)
            assertEquals(IntroTarget(Intro.TRUCK, 30, busId = 1, anchor), guide.target.value)

            guide.onBusTapped()
            assertNull(guide.target.value)
            assertEquals(Intro.TRUCK, awaitItem())

            update(engine, dt = 0.1f)
            assertNull(guide.target.value)
            update(engine)
            assertEquals(Intro.SPINNER, guide.target.value?.intro)

            guide.onBusTapped()
            assertEquals(Intro.SPINNER, awaitItem())
            update(engine)
            assertNull(guide.target.value)
        }
    }

    @Test
    fun `cham xe khi chua co gi hien thi khong tinh la da xem`() = runTest {
        val engine = engine(truck)
        guide.finished.test {
            update(engine, isAllowed = false)
            guide.onBusTapped()
            expectNoEvents()
            update(engine)
            assertEquals(Intro.TRUCK, guide.target.value?.intro)
        }
    }

    @Test
    fun `thu da xem hoac khong co tren san thi bo qua`() {
        guide.pending = listOf(Intro.FROZEN)
        update(engine(truck, spinner))
        assertNull(guide.target.value)
    }

    @Test
    fun `rao khong phai xe nen khong co cho dat nhan`() {
        update(engine(spinner.copy(isSpinner = false), fences = listOf(Fence(90f, 0f, 20f, openAfter = 5))))
        assertEquals(IntroTarget(Intro.COUNTDOWN_FENCE, 5), guide.target.value)
    }
}
