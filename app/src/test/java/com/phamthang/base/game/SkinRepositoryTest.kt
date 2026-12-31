package com.phamthang.base.game

import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.SkinCollection
import com.phamthang.base.repository.SkinRepositoryImpl
import com.phamthang.base.share_pref.SharePrefApp
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SkinRepositoryTest {
    private val prefs = mockk<SharePrefApp>(relaxUnitFun = true)
    private val repository = SkinRepositoryImpl(prefs)

    private fun saved(selected: String, vararg unlocked: String) {
        every { prefs.gameSkin } returns selected
        every { prefs.gameSkinsUnlocked } returns unlocked.toSet()
    }

    @Test
    fun `lan dau chi co xe bus thuong`() = runTest {
        saved("")
        assertEquals(SkinCollection(), repository.getSkins().getOrThrow())
    }

    @Test
    fun `bo qua ten skin la va skin chua mo`() = runTest {
        saved("TANK", "CAT", "KHONG_CO")
        val skins = repository.getSkins().getOrThrow()
        assertEquals(setOf(BusSkin.CLASSIC, BusSkin.CAT), skins.unlocked)
        assertEquals(BusSkin.CLASSIC, skins.selected)
    }

    @Test
    fun `mo them skin thi giu cac skin cu`() = runTest {
        saved("CAT", "CAT")
        repository.unlockSkin(BusSkin.TANK)
        verify { prefs.gameSkinsUnlocked = setOf("CAT", "TANK") }
    }

    @Test
    fun `skin da chon ma chua du dang thi dung xe thuong, van giu la da mo`() = runTest {
        saved("TANK", "TANK")
        val skins = repository.getSkins().getOrThrow()
        assertEquals(BusSkin.CLASSIC, skins.selected)
        assertEquals(setOf(BusSkin.CLASSIC, BusSkin.TANK), skins.unlocked)
    }
}
