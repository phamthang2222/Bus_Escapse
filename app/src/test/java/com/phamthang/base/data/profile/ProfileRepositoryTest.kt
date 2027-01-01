package com.phamthang.base.data.profile

import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.profile.Avatar
import com.phamthang.base.domain.profile.Badge
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileRepositoryTest {
    private val prefs = mockk<SharePrefApp>(relaxUnitFun = true)
    private val repository = ProfileRepositoryImpl(prefs)

    private fun saved(
        name: String = "",
        id: Int = 0,
        avatar: String = "",
        badge: String = "",
        avatars: Set<String> = emptySet(),
        badges: Set<String> = emptySet()
    ) {
        every { prefs.profileName } returns name
        every { prefs.profilePlayerId } returns id
        every { prefs.profileAvatar } returns avatar
        every { prefs.profileBadge } returns badge
        every { prefs.profileAvatarsUnlocked } returns avatars
        every { prefs.profileBadgesUnlocked } returns badges
    }

    @Test
    fun `lan dau tu tao ten, ID va luu lai`() = runTest {
        saved()
        val profile = repository.getProfile().getOrThrow()
        assertTrue(profile.name, Regex("Player\\d{4}").matches(profile.name))
        assertTrue(profile.playerId in 100_000..999_999)
        assertEquals(Avatar.CONDUCTOR, profile.avatar)
        assertEquals(Badge.MEDAL, profile.badge)
        verify { prefs.profileName = profile.name }
        verify { prefs.profilePlayerId = profile.playerId }
    }

    @Test
    fun `da co ten va ID thi giu nguyen`() = runTest {
        saved(name = "Mia21", id = 728_104, avatar = "GLASSES", badge = "CUP")
        val profile = repository.getProfile().getOrThrow()
        assertEquals("Mia21", profile.name)
        assertEquals(728_104, profile.playerId)
        assertEquals(Avatar.GLASSES, profile.avatar)
        assertEquals(Badge.CUP, profile.badge)
        verify(exactly = 0) { prefs.profileName = any() }
        verify(exactly = 0) { prefs.profilePlayerId = any() }
    }

    @Test
    fun `mon con khoa hoac ten la thi tro ve mon dau tien`() = runTest {
        saved(name = "Mia21", id = 728_104, avatar = "CORGI", badge = "KHONG_CO", badges = setOf("CROWN", "KHONG_CO"))
        val profile = repository.getProfile().getOrThrow()
        assertEquals(Avatar.CONDUCTOR, profile.avatar)
        assertEquals(Badge.MEDAL, profile.badge)
        assertEquals(Avatar.entries.take(5).toSet(), profile.unlockedAvatars)
        assertEquals(Badge.entries.take(5).toSet() + Badge.CROWN, profile.unlockedBadges)
    }

    @Test
    fun `mo them mon thi giu cac mon cu`() = runTest {
        saved(avatars = setOf("CORGI"), badges = setOf("BUS"))
        repository.unlockAvatar(Avatar.EXPLORER)
        repository.unlockBadge(Badge.CROWN)
        verify { prefs.profileAvatarsUnlocked = setOf("CORGI", "EXPLORER") }
        verify { prefs.profileBadgesUnlocked = setOf("BUS", "CROWN") }
    }

    @Test
    fun `khong luu ten sai luat`() = runTest {
        saved()
        assertTrue(repository.saveProfile("Mia!21", Avatar.CONDUCTOR, Badge.MEDAL).isFailure)
        verify(exactly = 0) { prefs.profileName = any() }
        assertTrue(repository.saveProfile("Mia21", Avatar.PINK_BOW, Badge.STAR).isSuccess)
        verify { prefs.profileName = "Mia21" }
        verify { prefs.profileAvatar = "PINK_BOW" }
        verify { prefs.profileBadge = "STAR" }
    }
}
