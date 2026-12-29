package com.phamthang.base.ui.feature.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.SkinCollection
import com.phamthang.base.repository.SkinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Skin của xe. Màn hình tự quyết định khi nào gọi [unlockSkin], ví dụ sau khi xem quảng cáo hoặc trả xu. */
@HiltViewModel
class SkinViewModel @Inject constructor(
    private val skinRepository: SkinRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SkinUiState>(SkinUiState.Loading)
    val uiState: StateFlow<SkinUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<SkinEvent>(Channel.UNLIMITED)
    val events: Flow<SkinEvent> = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch { refresh() }
    }

    /** Mở khóa vĩnh viễn [skin] rồi dùng luôn skin đó. */
    fun unlockSkin(skin: BusSkin) {
        viewModelScope.launch {
            skinRepository.unlockSkin(skin).onSuccess {
                eventChannel.send(SkinEvent.Unlocked(skin))
                select(skin)
            }
        }
    }

    /** Dùng [skin] cho mọi xe. Bỏ qua khi skin còn khóa hoặc đang được dùng. */
    fun selectSkin(skin: BusSkin) {
        val item = (_uiState.value as? SkinUiState.Success)?.items?.firstOrNull { it.skin == skin } ?: return
        if (!item.isUnlocked || item.isSelected) return
        viewModelScope.launch { select(skin) }
    }

    private suspend fun select(skin: BusSkin) {
        skinRepository.selectSkin(skin).onSuccess { eventChannel.send(SkinEvent.Selected(skin)) }
        refresh()
    }

    private suspend fun refresh() {
        val skins = skinRepository.getSkins().getOrDefault(SkinCollection())
        _uiState.value = SkinUiState.Success(
            items = BusSkin.entries.map { SkinItem(it, it in skins.unlocked, it == skins.selected) },
            selected = skins.selected
        )
    }
}
