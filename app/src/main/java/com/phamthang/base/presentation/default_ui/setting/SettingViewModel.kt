package com.phamthang.base.presentation.default_ui.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.game.GameRepository
import com.phamthang.base.domain.profile.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nhạc, âm thanh, rung dùng chung chỗ lưu với hộp thoại Settings trong lúc chơi. */
@HiltViewModel
class SettingViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    /** null khi chưa đọc xong từ máy. */
    private val _uiState = MutableStateFlow<SettingUiState?>(null)
    val uiState: StateFlow<SettingUiState?> = _uiState.asStateFlow()

    /** Gọi mỗi lần màn hình hiện ra, vì hồ sơ có thể vừa được sửa. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = SettingUiState(
                profile = profileRepository.getProfile().getOrNull(),
                isMusicOn = gameRepository.isMusicOn().getOrDefault(true),
                isSoundOn = gameRepository.isSoundOn().getOrDefault(true),
                isVibrationOn = gameRepository.isVibrationOn().getOrDefault(true)
            )
        }
    }

    fun setMusicOn(isOn: Boolean) {
        _uiState.update { it?.copy(isMusicOn = isOn) }
        viewModelScope.launch { gameRepository.setMusicOn(isOn) }
    }

    fun setSoundOn(isOn: Boolean) {
        _uiState.update { it?.copy(isSoundOn = isOn) }
        viewModelScope.launch { gameRepository.setSoundOn(isOn) }
    }

    fun setVibrationOn(isOn: Boolean) {
        _uiState.update { it?.copy(isVibrationOn = isOn) }
        viewModelScope.launch { gameRepository.setVibrationOn(isOn) }
    }
}
