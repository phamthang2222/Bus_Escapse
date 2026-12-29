package com.phamthang.base.game

import app.cash.turbine.test
import com.phamthang.base.repository.GameRepository
import com.phamthang.base.ui.feature.game.GameUiState
import com.phamthang.base.ui.feature.game.GameViewModel
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Levels
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.ui.feature.game.scene.SceneProgress
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private val repository = mockk<GameRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { repository.levelCount } returns 3
        coEvery { repository.getCurrentLevel() } returns Result.success(1)
        coEvery { repository.saveCurrentLevel(any()) } returns Result.success(Unit)
        coEvery { repository.getLevel(any()) } answers { Result.success(Levels.all[firstArg<Int>() - 1]) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val GameViewModel.success get() = uiState.value as GameUiState.Success

    private fun progress(attempt: Int, crashes: Int = 0, status: GameStatus = GameStatus.Playing) =
        SceneProgress(attempt, crashes, passengersLeft = 100, status = status)

    @Test
    fun `tai man dang choi do`() = runTest {
        coEvery { repository.getCurrentLevel() } returns Result.success(2)
        GameViewModel(repository).uiState.test {
            assertEquals(GameUiState.Loading, awaitItem())
            val state = awaitItem() as GameUiState.Success
            assertEquals(2, state.levelNumber)
            assertEquals(3, state.livesLeft)
            assertEquals(392, state.passengersLeft)
            assertTrue(state.hasNextLevel)
        }
    }

    @Test
    fun `loi tai man thi bao loi va thu lai duoc`() = runTest {
        coEvery { repository.getLevel(1) } returns Result.failure(IllegalStateException())
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(GameUiState.Error, viewModel.uiState.value)

        coEvery { repository.getLevel(1) } returns Result.success(Levels.all[0])
        viewModel.loadCurrentLevel()
        advanceUntilIdle()
        assertEquals(1, viewModel.success.levelNumber)
    }

    @Test
    fun `dam xe thi giam so luot con lai`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.onProgress(progress(attempt = 1, crashes = 2))
        assertEquals(1, viewModel.success.livesLeft)
        assertEquals(100, viewModel.success.passengersLeft)
    }

    @Test
    fun `choi lai thi bo qua so lieu cua luot cu`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.restart()
        advanceUntilIdle()
        viewModel.onProgress(progress(attempt = 1, crashes = 3, status = GameStatus.Lost(LoseReason.TOO_MANY_CRASHES)))

        assertEquals(2, viewModel.success.attempt)
        assertEquals(3, viewModel.success.livesLeft)
        assertEquals(GameStatus.Playing, viewModel.success.status)
    }

    @Test
    fun `thang thi luu man ke tiep mot lan`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        repeat(2) { viewModel.onProgress(progress(attempt = 1, status = GameStatus.Won)) }
        advanceUntilIdle()
        coVerify(exactly = 1) { repository.saveCurrentLevel(2) }

        viewModel.nextLevel()
        advanceUntilIdle()
        assertEquals(2, viewModel.success.levelNumber)
    }

    @Test
    fun `het man cuoi thi quay ve man dau`() = runTest {
        coEvery { repository.getCurrentLevel() } returns Result.success(3)
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.nextLevel()
        advanceUntilIdle()
        assertEquals(1, viewModel.success.levelNumber)
    }

    @Test
    fun `toc do x2 duoc giu khi choi lai`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.toggleSpeed()
        viewModel.restart()
        advanceUntilIdle()
        assertTrue(viewModel.success.isFast)
    }
}
