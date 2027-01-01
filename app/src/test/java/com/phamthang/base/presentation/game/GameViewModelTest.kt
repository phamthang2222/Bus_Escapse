package com.phamthang.base.presentation.game

import app.cash.turbine.test
import com.phamthang.base.domain.game.GameRepository
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.skill.Skill
import com.phamthang.base.engine.scene.SceneProgress
import com.phamthang.base.levelgen.TestLevels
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
class GameViewModelTest {
    private val repository = mockk<GameRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { repository.getLevelCount() } returns Result.success(3)
        coEvery { repository.getCurrentLevel() } returns Result.success(1)
        coEvery { repository.saveCurrentLevel(any()) } returns Result.success(Unit)
        coEvery { repository.isSoundOn() } returns Result.success(true)
        coEvery { repository.setSoundOn(any()) } returns Result.success(Unit)
        coEvery { repository.isMusicOn() } returns Result.success(true)
        coEvery { repository.setMusicOn(any()) } returns Result.success(Unit)
        coEvery { repository.isVibrationOn() } returns Result.success(true)
        coEvery { repository.setVibrationOn(any()) } returns Result.success(Unit)
        coEvery { repository.getUnlockedLevel() } returns Result.success(1)
        coEvery { repository.unlockLevel(any()) } returns Result.success(Unit)
        coEvery { repository.isGuideDone() } returns Result.success(true)
        coEvery { repository.setGuideDone() } returns Result.success(Unit)
        coEvery { repository.getSeenIntros() } returns Result.success(emptySet())
        coEvery { repository.setIntroSeen(any()) } returns Result.success(Unit)
        coEvery { repository.getSkillCounts() } returns Result.success(Skill.entries.associateWith { 1 })
        coEvery { repository.saveSkillCount(any(), any()) } returns Result.success(Unit)
        coEvery { repository.getLevel(any()) } answers { Result.success(TestLevels.all[firstArg<Int>() - 1]) }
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
            assertEquals(TestLevels.all[1].passengerCount, state.passengersLeft)
            assertTrue(state.hasNextLevel)
        }
    }

    @Test
    fun `loi tai man thi bao loi va thu lai duoc`() = runTest {
        coEvery { repository.getLevel(1) } returns Result.failure(IllegalStateException())
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(GameUiState.Error, viewModel.uiState.value)

        coEvery { repository.getLevel(1) } returns Result.success(TestLevels.all[0])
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
    fun `so tim theo tung man`() = runTest {
        coEvery { repository.getLevel(1) } returns Result.success(TestLevels.all[0].copy(lives = 1))
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(1, viewModel.success.livesLeft)

        viewModel.onProgress(progress(attempt = 1, crashes = 1))
        assertEquals(0, viewModel.success.livesLeft)
    }

    @Test
    fun `mo thang mot man bat ky`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.openLevel(3)
        advanceUntilIdle()
        assertEquals(3, viewModel.success.levelNumber)
        assertEquals(false, viewModel.success.hasNextLevel)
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

    @Test
    fun `tat tieng thi luu lai va giu khi choi lai`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.success.isSoundOn)
        viewModel.setSoundOn(false)
        assertEquals(false, viewModel.success.isSoundOn)
        advanceUntilIdle()
        coVerify(exactly = 1) { repository.setSoundOn(false) }

        coEvery { repository.isSoundOn() } returns Result.success(false)
        viewModel.restart()
        advanceUntilIdle()
        assertEquals(false, viewModel.success.isSoundOn)
    }

    @Test
    fun `dung skill thi tru mot luot va luu lai`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(1, viewModel.success.skillCount(Skill.CLEAR))

        viewModel.onSkillUsed(Skill.CLEAR)
        advanceUntilIdle()
        assertEquals(0, viewModel.success.skillCount(Skill.CLEAR))
        assertEquals(1, viewModel.success.skillCount(Skill.TOW_TRUCK))
        assertEquals(setOf(Skill.CLEAR), viewModel.success.usedSkills)
        coVerify { repository.saveSkillCount(Skill.CLEAR, 0) }
    }

    @Test
    fun `xem quang cao thi them mot luot`() = runTest {
        coEvery { repository.getSkillCounts() } returns Result.success(emptyMap())
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.addSkill(Skill.REFRESH)
        advanceUntilIdle()
        assertEquals(1, viewModel.success.skillCount(Skill.REFRESH))
        coVerify { repository.saveSkillCount(Skill.REFRESH, 1) }
    }

    @Test
    fun `choi lai thi moi skill dung duoc lan nua`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.onSkillUsed(Skill.REFRESH)
        viewModel.restart()
        advanceUntilIdle()
        assertTrue(viewModel.success.usedSkills.isEmpty())
    }

    @Test
    fun `lan dau choi man 1 thi huong dan, cham xong thi thoi`() = runTest {
        coEvery { repository.isGuideDone() } returns Result.success(false)
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.success.isGuiding)

        viewModel.finishGuide()
        advanceUntilIdle()
        assertFalse(viewModel.success.isGuiding)
        coVerify(exactly = 1) { repository.setGuideDone() }
    }

    @Test
    fun `da huong dan roi hoac dang o man khac thi khong huong dan`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.success.isGuiding)

        coEvery { repository.isGuideDone() } returns Result.success(false)
        viewModel.openLevel(2)
        advanceUntilIdle()
        assertFalse(viewModel.success.isGuiding)

        viewModel.finishGuide()
        advanceUntilIdle()
        coVerify(exactly = 0) { repository.setGuideDone() }
    }

    @Test
    fun `chi gioi thieu nhung thu chua gap va luu lai khi xem xong`() = runTest {
        coEvery { repository.getSeenIntros() } returns Result.success(setOf(Intro.SMALL_BUS, Intro.TRUCK))
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(Intro.entries - Intro.SMALL_BUS - Intro.TRUCK, viewModel.success.pendingIntros)

        viewModel.finishIntro(Intro.KEY)
        advanceUntilIdle()
        assertFalse(Intro.KEY in viewModel.success.pendingIntros)
        coVerify(exactly = 1) { repository.setIntroSeen(Intro.KEY) }
    }

    @Test
    fun `khong doc duoc danh sach da gap thi khong gioi thieu gi`() = runTest {
        coEvery { repository.getSeenIntros() } returns Result.failure(IllegalStateException())
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        assertEquals(emptyList<Intro>(), viewModel.success.pendingIntros)
    }

    @Test
    fun `chon, doi va bo chon xe de keo`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.selectTowBus(3)
        assertNull(viewModel.success.towSelection)

        viewModel.startTowSelection()
        assertEquals(TowSelection(busId = null), viewModel.success.towSelection)
        viewModel.selectTowBus(3)
        viewModel.selectTowBus(5)
        assertEquals(5, viewModel.success.towSelection?.busId)
        viewModel.selectTowBus(5)
        assertEquals(TowSelection(busId = null), viewModel.success.towSelection)

        viewModel.endTowSelection()
        assertNull(viewModel.success.towSelection)
    }

    @Test
    fun `choi lai thi thoi chon xe de keo`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.startTowSelection()
        viewModel.restart()
        advanceUntilIdle()
        assertNull(viewModel.success.towSelection)
    }

    @Test
    fun `nhac va rung luu rieng tung muc`() = runTest {
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.setMusicOn(false)
        viewModel.setVibrationOn(false)
        advanceUntilIdle()
        val state = viewModel.uiState.value as GameUiState.Success
        assertEquals(listOf(false, true, false), listOf(state.isMusicOn, state.isSoundOn, state.isVibrationOn))
        coVerify(exactly = 1) { repository.setMusicOn(false) }
        coVerify(exactly = 1) { repository.setVibrationOn(false) }
        coVerify(exactly = 0) { repository.setSoundOn(any()) }
    }

    @Test
    fun `thang thi mo man ke tiep, choi lai man cu thi khong khoa bot`() = runTest {
        coEvery { repository.getUnlockedLevel() } returns Result.success(1)
        val viewModel = GameViewModel(repository)
        advanceUntilIdle()
        viewModel.onProgress(progress(attempt = 1, status = GameStatus.Won))
        advanceUntilIdle()
        assertEquals(2, (viewModel.uiState.value as GameUiState.Success).unlockedLevel)
        coVerify(exactly = 1) { repository.unlockLevel(2) }

        coEvery { repository.getUnlockedLevel() } returns Result.success(3)
        viewModel.openLevel(1)
        advanceUntilIdle()
        viewModel.onProgress(progress(attempt = 2, status = GameStatus.Won))
        advanceUntilIdle()
        assertEquals(3, (viewModel.uiState.value as GameUiState.Success).unlockedLevel)
    }
}
