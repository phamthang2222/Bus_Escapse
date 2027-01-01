package com.phamthang.base.presentation.default_ui.setting

import com.phamthang.base.domain.game.GameRepository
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingViewModelTest {
    private val profile = PlayerProfile("Mia21", Avatar.CONDUCTOR, Badge.MEDAL, 728_104, emptySet(), emptySet())
    private val gameRepository = mockk<GameRepository>()
    private val profileRepository = mockk<ProfileRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { profileRepository.getProfile() } returns Result.success(profile)
        coEvery { gameRepository.isMusicOn() } returns Result.success(true)
        coEvery { gameRepository.isSoundOn() } returns Result.success(false)
        coEvery { gameRepository.isVibrationOn() } returns Result.success(true)
        coEvery { gameRepository.setMusicOn(any()) } returns Result.success(Unit)
        coEvery { gameRepository.setSoundOn(any()) } returns Result.success(Unit)
        coEvery { gameRepository.setVibrationOn(any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `hien ho so va cai dat da luu`() = runTest {
        val viewModel = SettingViewModel(gameRepository, profileRepository)
        assertNull(viewModel.uiState.value)
        viewModel.load()
        advanceUntilIdle()
        assertEquals(SettingUiState(profile, isMusicOn = true, isSoundOn = false, isVibrationOn = true), viewModel.uiState.value)
    }

    @Test
    fun `gat cong tac thi luu ngay`() = runTest {
        val viewModel = SettingViewModel(gameRepository, profileRepository)
        viewModel.load()
        advanceUntilIdle()
        viewModel.setMusicOn(false)
        viewModel.setSoundOn(true)
        viewModel.setVibrationOn(false)
        advanceUntilIdle()
        assertEquals(SettingUiState(profile, isMusicOn = false, isSoundOn = true, isVibrationOn = false), viewModel.uiState.value)
        coVerify(exactly = 1) { gameRepository.setMusicOn(false) }
        coVerify(exactly = 1) { gameRepository.setSoundOn(true) }
        coVerify(exactly = 1) { gameRepository.setVibrationOn(false) }
    }

    @Test
    fun `sua ho so xong quay lai thi hien ten moi`() = runTest {
        val viewModel = SettingViewModel(gameRepository, profileRepository)
        viewModel.load()
        advanceUntilIdle()
        coEvery { profileRepository.getProfile() } returns Result.success(profile.copy(name = "Oppa"))
        viewModel.load()
        advanceUntilIdle()
        assertEquals("Oppa", viewModel.uiState.value?.profile?.name)
    }
}
