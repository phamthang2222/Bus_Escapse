package com.phamthang.base.presentation.skin

import app.cash.turbine.test
import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.domain.skin.MapSkinCollection
import com.phamthang.base.domain.skin.MapSkinRepository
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
class MapSkinViewModelTest {
    private var saved = MapSkinCollection()
    private val repository = mockk<MapSkinRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { repository.getMaps() } answers { Result.success(saved) }
        coEvery { repository.selectMap(any()) } answers {
            saved = saved.copy(selected = firstArg())
            Result.success(Unit)
        }
        coEvery { repository.unlockMap(any()) } answers {
            saved = saved.copy(unlocked = saved.unlocked + firstArg<MapSkin>())
            Result.success(Unit)
        }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val MapSkinViewModel.success get() = uiState.value as MapSkinUiState.Success
    private fun MapSkinViewModel.item(map: MapSkin) = success.items.first { it.map == map }

    @Test
    fun `hien du cac map voi trang thai da luu`() = runTest {
        val viewModel = MapSkinViewModel(repository)
        assertEquals(MapSkinUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(MapSkin.entries, viewModel.success.items.map { it.map })
        assertEquals(listOf(MapSkin.CLASSIC), viewModel.success.items.filter { it.isUnlocked }.map { it.map })
        assertEquals(MapSkin.CLASSIC, viewModel.success.previewed.map)
        assertEquals(MapSkin.CLASSIC, viewModel.success.selected)
    }

    @Test
    fun `chon map da mo thi doi map va bao ve`() = runTest {
        saved = saved.copy(unlocked = setOf(MapSkin.CLASSIC, MapSkin.WINTER))
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.selectMap(MapSkin.WINTER)
            assertEquals(MapSkinEvent.Selected(MapSkin.WINTER), awaitItem())
            advanceUntilIdle()
            assertEquals(MapSkin.WINTER, viewModel.success.selected)
            assertEquals(false, viewModel.item(MapSkin.CLASSIC).isSelected)
            // Chọn lại map đang dùng thì không báo nữa
            viewModel.selectMap(MapSkin.WINTER)
            advanceUntilIdle()
            expectNoEvents()
        }
    }

    @Test
    fun `khong chon duoc map con khoa`() = runTest {
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        viewModel.selectMap(MapSkin.MARINA)
        advanceUntilIdle()
        assertEquals(MapSkin.CLASSIC, viewModel.success.selected)
        coVerify(exactly = 0) { repository.selectMap(any()) }
    }

    @Test
    fun `mo khoa thi dung luon map do`() = runTest {
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        viewModel.events.test {
            viewModel.unlockMap(MapSkin.SAKURA)
            assertEquals(MapSkinEvent.Unlocked(MapSkin.SAKURA), awaitItem())
            assertEquals(MapSkinEvent.Selected(MapSkin.SAKURA), awaitItem())
        }
        advanceUntilIdle()
        assertEquals(true, viewModel.item(MapSkin.SAKURA).isUnlocked)
        assertEquals(MapSkin.SAKURA, viewModel.success.selected)
    }

    @Test
    fun `luu mo khoa that bai thi map van khoa`() = runTest {
        coEvery { repository.unlockMap(any()) } returns Result.failure(IllegalStateException())
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        viewModel.unlockMap(MapSkin.SAKURA)
        advanceUntilIdle()
        assertEquals(false, viewModel.item(MapSkin.SAKURA).isUnlocked)
        assertEquals(MapSkin.CLASSIC, viewModel.success.selected)
    }

    @Test
    fun `xem truoc map con khoa thi san choi chua doi`() = runTest {
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        viewModel.preview(MapSkin.CITY_PARK)
        assertEquals(MapSkin.CITY_PARK, viewModel.success.previewed.map)
        assertEquals(listOf(MapSkin.CITY_PARK), viewModel.success.items.filter { it.isPreviewed }.map { it.map })
        assertEquals(MapSkin.CLASSIC, viewModel.success.selected)
        coVerify(exactly = 0) { repository.selectMap(any()) }
    }

    @Test
    fun `doc lai thi thay map vua doi o man hinh khac va giu map dang xem`() = runTest {
        val viewModel = MapSkinViewModel(repository)
        advanceUntilIdle()
        saved = MapSkinCollection(MapSkin.WINTER, setOf(MapSkin.CLASSIC, MapSkin.WINTER))
        viewModel.loadMaps()
        advanceUntilIdle()
        assertEquals(MapSkin.WINTER, viewModel.success.selected)
        assertEquals(MapSkin.CLASSIC, viewModel.success.previewed.map)
    }
}
