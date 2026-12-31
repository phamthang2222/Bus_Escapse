package com.phamthang.base.home

import com.phamthang.base.repository.GameRepository
import com.phamthang.base.ui.feature.home.HomeUiState
import com.phamthang.base.ui.feature.home.HomeVM
import io.mockk.coEvery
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
class HomeVMTest {
    private val repository = mockk<GameRepository>()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `hien man dang choi do va cap nhat khi quay lai`() = runTest {
        coEvery { repository.getCurrentLevel() } returns Result.success(4)
        val viewModel = HomeVM(repository)
        assertEquals(HomeUiState.Loading, viewModel.uiState.value)

        viewModel.loadLevel()
        advanceUntilIdle()
        assertEquals(HomeUiState.Success(4), viewModel.uiState.value)

        coEvery { repository.getCurrentLevel() } returns Result.success(5)
        viewModel.loadLevel()
        advanceUntilIdle()
        assertEquals(HomeUiState.Success(5), viewModel.uiState.value)
    }

    @Test
    fun `khong doc duoc man da luu thi hien man 1`() = runTest {
        coEvery { repository.getCurrentLevel() } returns Result.failure(IllegalStateException())
        val viewModel = HomeVM(repository)
        viewModel.loadLevel()
        advanceUntilIdle()
        assertEquals(HomeUiState.Success(1), viewModel.uiState.value)
    }
}
