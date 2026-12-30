package com.phamthang.base.game

import com.phamthang.base.domain.game.Bus
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.ui.feature.game.scene.GameSound
import com.phamthang.base.ui.feature.game.scene.toSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameSoundTest {
    private val bus = Bus(0, TestLevels.all[0].buses[0])

    @Test
    fun `tieng xe chay doi theo skin`() {
        assertEquals(GameSound.LAUNCH, GameEvent.Launched(bus).toSound(BusSkin.CLASSIC))
        assertEquals(GameSound.LAUNCH_SPORT, GameEvent.Launched(bus).toSound(BusSkin.FORMULA))
        assertEquals(GameSound.LAUNCH_HEAVY, GameEvent.Launched(bus).toSound(BusSkin.TANK))
        assertEquals(GameSound.LAUNCH_CAT, GameEvent.Launched(bus).toSound(BusSkin.CAT))
    }

    @Test
    fun `cac tieng khac giong nhau o moi skin`() {
        for (skin in BusSkin.entries) {
            assertEquals(GameSound.CRASH, GameEvent.Crashed(bus, null).toSound(skin))
            assertEquals(GameSound.BUS_FULL, GameEvent.BusFilled(bus).toSound(skin))
            assertEquals(GameSound.LAUNCH_HEAVY, GameEvent.Towed(bus).toSound(skin))
            assertEquals(GameSound.SKIN_SELECT, GameEvent.Refreshed(listOf(bus)).toSound(skin))
            assertNull(GameEvent.DockLocked(0).toSound(skin))
        }
    }
}
