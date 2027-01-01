package com.phamthang.base.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.game.GameRepository
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.skill.Skill
import com.phamthang.base.engine.scene.SceneProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class GameViewModel @Inject constructor(
    private val gameRepository: GameRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var attempt = 0
    private var isFast = false
    private var loadJob: Job? = null

    init {
        loadCurrentLevel()
    }

    /** Vào màn đang chơi dở; cũng dùng khi bấm thử lại sau lỗi tải màn. */
    fun loadCurrentLevel() = load { gameRepository.getCurrentLevel().getOrDefault(FIRST_LEVEL) }

    fun restart() {
        val state = _uiState.value as? GameUiState.Success ?: return
        load { state.levelNumber }
    }

    /** Sang màn kế tiếp, hoặc quay về màn đầu khi đã hết màn. */
    fun nextLevel() {
        val state = _uiState.value as? GameUiState.Success ?: return
        load { followingLevel(state) }
    }

    fun openLevel(number: Int) = load { number }

    fun toggleSpeed() {
        isFast = !isFast
        updateSuccess { it.copy(isFast = isFast) }
    }

    fun setSoundOn(isOn: Boolean) {
        updateSuccess { it.copy(isSoundOn = isOn) }
        viewModelScope.launch { gameRepository.setSoundOn(isOn) }
    }

    /** Game chưa có nhạc nền, nên hiện tại chỉ lưu lựa chọn. */
    fun setMusicOn(isOn: Boolean) {
        updateSuccess { it.copy(isMusicOn = isOn) }
        viewModelScope.launch { gameRepository.setMusicOn(isOn) }
    }

    fun setVibrationOn(isOn: Boolean) {
        updateSuccess { it.copy(isVibrationOn = isOn) }
        viewModelScope.launch { gameRepository.setVibrationOn(isOn) }
    }

    /** Người chơi đã chạm đúng xe được chỉ; từ giờ không hướng dẫn nữa. */
    fun finishGuide() {
        if ((_uiState.value as? GameUiState.Success)?.isGuiding != true) return
        updateSuccess { it.copy(isGuiding = false) }
        viewModelScope.launch { gameRepository.setGuideDone() }
    }

    /** Người chơi đã xem câu giới thiệu [intro]; từ giờ không hiện lại. */
    fun finishIntro(intro: Intro) {
        updateSuccess { it.copy(pendingIntros = it.pendingIntros - intro) }
        viewModelScope.launch { gameRepository.setIntroSeen(intro) }
    }

    fun startTowSelection() = updateSuccess { it.copy(towSelection = TowSelection()) }

    /** Chọn xe [busId] để kéo; chạm lại vào xe đang chọn thì bỏ chọn. */
    fun selectTowBus(busId: Int) = updateSuccess { state ->
        val selection = state.towSelection ?: return@updateSuccess state
        state.copy(towSelection = TowSelection(busId.takeIf { it != selection.busId }))
    }

    /** Đóng phần chọn xe, dù đã kéo hay bấm hủy. */
    fun endTowSelection() = updateSuccess { it.copy(towSelection = null) }

    /** Tặng thêm một lượt, ví dụ sau khi xem hết quảng cáo. */
    fun addSkill(skill: Skill) = changeSkillCount(skill, 1)

    /** Skill vừa có tác dụng: trừ một lượt và không cho dùng lại trong lượt chơi này. */
    fun onSkillUsed(skill: Skill) {
        updateSuccess { it.copy(usedSkills = it.usedSkills + skill) }
        changeSkillCount(skill, -1)
    }

    private fun changeSkillCount(skill: Skill, change: Int) {
        val state = _uiState.value as? GameUiState.Success ?: return
        val count = (state.skillCount(skill) + change).coerceAtLeast(0)
        updateSuccess { it.copy(skillCounts = it.skillCounts + (skill to count)) }
        viewModelScope.launch { gameRepository.saveSkillCount(skill, count) }
    }

    fun onProgress(progress: SceneProgress) {
        val before = _uiState.value as? GameUiState.Success ?: return
        if (progress.attempt != before.attempt) return
        updateSuccess {
            it.copy(
                livesLeft = (it.level.lives - progress.crashes).coerceAtLeast(0),
                passengersLeft = progress.passengersLeft,
                status = progress.status,
                isAlmostLost = progress.isAlmostLost
            )
        }
        if (progress.status == GameStatus.Won && before.status != GameStatus.Won) {
            val unlockedLevel = maxOf(before.unlockedLevel, before.levelNumber + 1)
            updateSuccess { it.copy(unlockedLevel = unlockedLevel) }
            viewModelScope.launch {
                gameRepository.saveCurrentLevel(followingLevel(before))
                gameRepository.unlockLevel(unlockedLevel)
            }
        }
    }

    private fun load(number: suspend () -> Int) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val levelNumber = number()
            val isSoundOn = gameRepository.isSoundOn().getOrDefault(true)
            val isMusicOn = gameRepository.isMusicOn().getOrDefault(true)
            val isVibrationOn = gameRepository.isVibrationOn().getOrDefault(true)
            val unlockedLevel = gameRepository.getUnlockedLevel().getOrDefault(levelNumber)
            val skillCounts = gameRepository.getSkillCounts().getOrDefault(emptyMap())
            val isGuiding = levelNumber == FIRST_LEVEL && !gameRepository.isGuideDone().getOrDefault(true)
            val seenIntros = gameRepository.getSeenIntros().getOrDefault(Intro.entries.toSet())
            val levelCount = gameRepository.getLevelCount().getOrDefault(levelNumber)
            _uiState.value = gameRepository.getLevel(levelNumber).fold(
                onSuccess = { level ->
                    GameUiState.Success(
                        level = level,
                        levelNumber = levelNumber,
                        attempt = ++attempt,
                        livesLeft = level.lives,
                        passengersLeft = level.passengerCount,
                        isFast = isFast,
                        isSoundOn = isSoundOn,
                        isMusicOn = isMusicOn,
                        isVibrationOn = isVibrationOn,
                        levelCount = levelCount,
                        unlockedLevel = unlockedLevel,
                        status = GameStatus.Playing,
                        skillCounts = skillCounts,
                        isGuiding = isGuiding,
                        pendingIntros = Intro.entries - seenIntros
                    )
                },
                onFailure = { GameUiState.Error }
            )
        }
    }

    private fun followingLevel(state: GameUiState.Success) =
        if (state.hasNextLevel) state.levelNumber + 1 else FIRST_LEVEL

    private fun updateSuccess(change: (GameUiState.Success) -> GameUiState.Success) {
        _uiState.update { if (it is GameUiState.Success) change(it) else it }
    }

    private companion object {
        const val FIRST_LEVEL = 1
    }
}
