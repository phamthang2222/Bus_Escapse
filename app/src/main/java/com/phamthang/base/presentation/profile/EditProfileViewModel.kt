package com.phamthang.base.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.profile.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Sửa hồ sơ người chơi. Màn hình tự quyết định khi nào gọi [unlock], ví dụ sau khi xem quảng cáo. */
@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<EditProfileUiState>(EditProfileUiState.Loading)
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<EditProfileEvent>(Channel.UNLIMITED)
    val events: Flow<EditProfileEvent> = eventChannel.receiveAsFlow()

    private var isSaving = false

    init {
        viewModelScope.launch {
            profileRepository.getProfile().onSuccess { profile ->
                _uiState.value = EditProfileUiState.Success(
                    name = profile.name,
                    avatar = profile.avatar,
                    badge = profile.badge,
                    unlockedAvatars = profile.unlockedAvatars,
                    unlockedBadges = profile.unlockedBadges
                )
            }
        }
    }

    fun setName(name: String) = update { it.copy(name = name) }

    fun openTab(tab: ProfileTab) = update { it.copy(tab = tab) }

    /** Chọn một món đã mở khóa. Bỏ qua món còn khóa. */
    fun select(choice: ProfileChoice) = update { state ->
        when (choice) {
            is ProfileChoice.OfAvatar ->
                if (choice.avatar in state.unlockedAvatars) state.copy(avatar = choice.avatar) else state

            is ProfileChoice.OfBadge ->
                if (choice.badge in state.unlockedBadges) state.copy(badge = choice.badge) else state
        }
    }

    /** Đánh dấu món đang chờ quảng cáo; null khi người chơi bỏ dở. */
    fun setPending(choice: ProfileChoice?) = update { it.copy(pending = choice) }

    /** Mở khóa vĩnh viễn [choice] rồi chọn luôn món đó. */
    fun unlock(choice: ProfileChoice) {
        viewModelScope.launch {
            when (choice) {
                is ProfileChoice.OfAvatar -> profileRepository.unlockAvatar(choice.avatar)
                is ProfileChoice.OfBadge -> profileRepository.unlockBadge(choice.badge)
            }.onSuccess {
                update { state ->
                    when (choice) {
                        is ProfileChoice.OfAvatar -> state.copy(unlockedAvatars = state.unlockedAvatars + choice.avatar)
                        is ProfileChoice.OfBadge -> state.copy(unlockedBadges = state.unlockedBadges + choice.badge)
                    }
                }
                select(choice)
                eventChannel.send(EditProfileEvent.Unlocked(choice))
            }
            setPending(null)
        }
    }

    /** Lưu bản nháp. Bỏ qua khi tên chưa hợp lệ. */
    fun confirm() {
        val state = _uiState.value as? EditProfileUiState.Success ?: return
        if (!state.canConfirm || isSaving) return
        isSaving = true
        viewModelScope.launch {
            profileRepository.saveProfile(state.name, state.avatar, state.badge)
                .onSuccess { eventChannel.send(EditProfileEvent.Saved) }
            isSaving = false
        }
    }

    private fun update(change: (EditProfileUiState.Success) -> EditProfileUiState.Success) {
        val state = _uiState.value as? EditProfileUiState.Success ?: return
        _uiState.value = change(state)
    }
}
