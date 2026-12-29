package com.phamthang.base.game

import app.cash.turbine.test
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.SkinCollection
import com.phamthang.base.repository.SkinRepository
import com.phamthang.base.ui.feature.game.SkinEvent
import com.phamthang.base.ui.feature.game.SkinUiState
import com.phamthang.base.ui.feature.game.SkinViewModel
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SkinViewModelTest {
    private var saved = SkinCollection(BusSkin.CLASSIC, setOf(BusSkin.CLASSIC, BusSkin.CAT))
    private val repository = mockk<SkinRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { repository.getSkins() } answers { Result.success(saved) }
        coEvery { repository.selectSkin(any()) } answers {
            saved = saved.copy(selected = firstArg())
            Result.success(Unit)
        }
        coEvery { repository.unlockSkin(any()) } answers {
            saved = saved.copy(unlocked = saved.unlocked + firstArg<BusSkin>())
            Result.success(Unit)
        }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val SkinViewModel.success get() = uiState.value as SkinUiState.Success
    private fun SkinViewModel.item(skin: BusSkin) = success.items.first { it.skin == skin }

    @Test
    fun `hien du moi skin voi trang thai da luu`() = runTest {
        val viewModel = SkinViewModel(repository)
        assertEquals(SkinUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(BusSkin.entries.toList(), viewModel.success.items.map { it.skin })
        assertEquals(listOf(BusSkin.CLASSIC, BusSkin.CAT), viewModel.success.items.filter { it.isUnlocked }.map { it.skin })
        assertEquals(BusSkin.CLASSIC, viewModel.success.selected)
    }

    @Test
    fun `chon skin da mo thi doi xe va bao ve`() = runTest {
        val viewModel = SkinViewModel(repository)
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.selectSkin(BusSkin.CAT)
            assertEquals(SkinEvent.Selected(BusSkin.CAT), awaitItem())
            advanceUntilIdle()
            assertEquals(BusSkin.CAT, viewModel.success.selected)
            assertEquals(false, viewModel.item(BusSkin.CLASSIC).isSelected)
            // Chọn lại skin đang dùng thì không báo nữa
            viewModel.selectSkin(BusSkin.CAT)
            advanceUntilIdle()
            expectNoEvents()
        }
    }

    @Test
    fun `khong chon duoc skin con khoa`() = runTest {
        val viewModel = SkinViewModel(repository)
        advanceUntilIdle()
        viewModel.selectSkin(BusSkin.TANK)
        advanceUntilIdle()
        assertEquals(BusSkin.CLASSIC, viewModel.success.selected)
        coVerify(exactly = 0) { repository.selectSkin(any()) }
    }

    @Test
    fun `mo khoa thi dung luon skin do`() = runTest {
        val viewModel = SkinViewModel(repository)
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.unlockSkin(BusSkin.TANK)
            assertEquals(SkinEvent.Unlocked(BusSkin.TANK), awaitItem())
            assertEquals(SkinEvent.Selected(BusSkin.TANK), awaitItem())
        }
        advanceUntilIdle()
        assertEquals(true, viewModel.item(BusSkin.TANK).isUnlocked)
        assertEquals(BusSkin.TANK, viewModel.success.selected)
    }

    @Test
    fun `luu mo khoa that bai thi skin van khoa`() = runTest {
        coEvery { repository.unlockSkin(any()) } returns Result.failure(IllegalStateException())
        val viewModel = SkinViewModel(repository)
        advanceUntilIdle()
        viewModel.unlockSkin(BusSkin.TANK)
        advanceUntilIdle()
        assertEquals(false, viewModel.item(BusSkin.TANK).isUnlocked)
        assertEquals(BusSkin.CLASSIC, viewModel.success.selected)
    }
}
