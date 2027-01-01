package com.phamthang.base.presentation.profile

import app.cash.turbine.test
import com.phamthang.base.domain.profile.Avatar
import com.phamthang.base.domain.profile.Badge
import com.phamthang.base.domain.profile.PlayerProfile
import com.phamthang.base.domain.profile.ProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditProfileViewModelTest {
    private val repository = mockk<ProfileRepository>()
    private val corgi = ProfileChoice.OfAvatar(Avatar.CORGI)
    private val crown = ProfileChoice.OfBadge(Badge.CROWN)

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { repository.getProfile() } returns Result.success(
            PlayerProfile(
                name = "Mia21",
                avatar = Avatar.CONDUCTOR,
                badge = Badge.MEDAL,
                playerId = 728_104,
                unlockedAvatars = Avatar.entries.filter { it.isFree }.toSet(),
                unlockedBadges = Badge.entries.filter { it.isFree }.toSet()
            )
        )
        coEvery { repository.saveProfile(any(), any(), any()) } returns Result.success(Unit)
        coEvery { repository.unlockAvatar(any()) } returns Result.success(Unit)
        coEvery { repository.unlockBadge(any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val EditProfileViewModel.success get() = uiState.value as EditProfileUiState.Success

    @Test
    fun `mo man thi hien ho so da luu o the Avatar`() = runTest {
        val viewModel = EditProfileViewModel(repository)
        assertEquals(EditProfileUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        val state = viewModel.success
        assertEquals("Mia21", state.name)
        assertEquals(ProfileTab.AVATAR, state.tab)
        assertEquals(Avatar.entries.map { ProfileChoice.OfAvatar(it) }, state.items.map { it.choice })
        assertEquals(listOf(true) + List(7) { false }, state.items.map { it.isSelected })
        assertEquals(List(5) { true } + List(3) { false }, state.items.map { it.isUnlocked })
    }

    @Test
    fun `ten sai ky tu thi bao loi va khong luu, o trong chi khoa nut`() = runTest {
        val viewModel = EditProfileViewModel(repository)
        advanceUntilIdle()
        viewModel.setName("Mia!21")
        assertTrue(viewModel.success.hasNameError)
        assertFalse(viewModel.success.canConfirm)
        viewModel.confirm()
        viewModel.setName("")
        assertFalse(viewModel.success.hasNameError)
        assertFalse(viewModel.success.canConfirm)
        viewModel.confirm()
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.saveProfile(any(), any(), any()) }
    }

    @Test
    fun `chi luu khi bam Confirm`() = runTest {
        val viewModel = EditProfileViewModel(repository)
        advanceUntilIdle()
        viewModel.setName("Oppa")
        viewModel.select(ProfileChoice.OfAvatar(Avatar.GLASSES))
        viewModel.openTab(ProfileTab.BADGE)
        viewModel.select(ProfileChoice.OfBadge(Badge.STAR))
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.saveProfile(any(), any(), any()) }
        viewModel.events.test {
            viewModel.confirm()
            viewModel.confirm()
            assertEquals(EditProfileEvent.Saved, awaitItem())
            advanceUntilIdle()
            expectNoEvents()
        }
        coVerify(exactly = 1) { repository.saveProfile("Oppa", Avatar.GLASSES, Badge.STAR) }
    }

    @Test
    fun `mon con khoa thi khong chon duoc`() = runTest {
        val viewModel = EditProfileViewModel(repository)
        advanceUntilIdle()
        viewModel.select(corgi)
        viewModel.select(crown)
        assertEquals(Avatar.CONDUCTOR, viewModel.success.avatar)
        assertEquals(Badge.MEDAL, viewModel.success.badge)
    }

    @Test
    fun `xem xong quang cao thi mo khoa vinh vien va chon luon`() = runTest {
        val viewModel = EditProfileViewModel(repository)
        advanceUntilIdle()
        viewModel.setPending(corgi)
        assertEquals(listOf(corgi), viewModel.success.items.filter { it.isPending }.map { it.choice })
        viewModel.events.test {
            viewModel.unlock(corgi)
            assertEquals(EditProfileEvent.Unlocked(corgi), awaitItem())
        }
        advanceUntilIdle()
        assertEquals(Avatar.CORGI, viewModel.success.avatar)
        assertTrue(Avatar.CORGI in viewModel.success.unlockedAvatars)
        assertNull(viewModel.success.pending)
        viewModel.unlock(crown)
        advanceUntilIdle()
        assertEquals(Badge.CROWN, viewModel.success.badge)
        coVerify(exactly = 1) { repository.unlockAvatar(Avatar.CORGI) }
        coVerify(exactly = 1) { repository.unlockBadge(Badge.CROWN) }
        coVerify(exactly = 0) { repository.saveProfile(any(), any(), any()) }
    }

    @Test
    fun `luu mo khoa that bai thi mon do van khoa`() = runTest {
        coEvery { repository.unlockAvatar(any()) } returns Result.failure(IllegalStateException())
        val viewModel = EditProfileViewModel(repository)
        advanceUntilIdle()
        viewModel.setPending(corgi)
        viewModel.unlock(corgi)
        advanceUntilIdle()
        assertEquals(Avatar.CONDUCTOR, viewModel.success.avatar)
        assertFalse(Avatar.CORGI in viewModel.success.unlockedAvatars)
        assertNull(viewModel.success.pending)
    }
}
