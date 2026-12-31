package com.phamthang.base.data.skin

import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.domain.skin.MapSkinCollection
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MapSkinRepositoryTest {
    private val prefs = mockk<SharePrefApp>(relaxUnitFun = true)
    private val repository = MapSkinRepositoryImpl(prefs)

    private fun saved(selected: String, vararg unlocked: String) {
        every { prefs.gameMap } returns selected
        every { prefs.gameMapsUnlocked } returns unlocked.toSet()
    }

    @Test
    fun `lan dau chi co map classic`() = runTest {
        saved("")
        assertEquals(MapSkinCollection(), repository.getMaps().getOrThrow())
    }

    @Test
    fun `doc lai map dang dung va cac map da mo`() = runTest {
        saved("SAKURA", "SAKURA", "WINTER")
        assertEquals(
            MapSkinCollection(MapSkin.SAKURA, setOf(MapSkin.CLASSIC, MapSkin.SAKURA, MapSkin.WINTER)),
            repository.getMaps().getOrThrow()
        )
    }

    @Test
    fun `bo qua ten map la va map chua mo`() = runTest {
        saved("MARINA", "WINTER", "KHONG_CO")
        val maps = repository.getMaps().getOrThrow()
        assertEquals(setOf(MapSkin.CLASSIC, MapSkin.WINTER), maps.unlocked)
        assertEquals(MapSkin.CLASSIC, maps.selected)
    }

    @Test
    fun `mo them map thi giu cac map cu`() = runTest {
        saved("WINTER", "WINTER")
        repository.unlockMap(MapSkin.MARINA)
        verify { prefs.gameMapsUnlocked = setOf("WINTER", "MARINA") }
    }

    @Test
    fun `luu map vua chon`() = runTest {
        repository.selectMap(MapSkin.CITY_PARK)
        verify { prefs.gameMap = "CITY_PARK" }
    }
}
