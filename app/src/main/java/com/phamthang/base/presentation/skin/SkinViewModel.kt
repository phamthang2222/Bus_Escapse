package com.phamthang.base.presentation.skin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.domain.skin.SkinCollection
import com.phamthang.base.domain.skin.SkinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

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
        loadSkins()
    }

    /** Đọc lại từ máy, vì skin có thể vừa được đổi ở màn hình khác. */
    fun loadSkins() {
        viewModelScope.launch { refresh() }
    }

    /** Xem trước [skin], kể cả skin còn khóa. Xe trong game chưa đổi. */
    fun preview(skin: BusSkin) {
        val state = _uiState.value as? SkinUiState.Success ?: return
        _uiState.value = createState(state.items.map { it.copy(isPreviewed = it.skin == skin) }) ?: return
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
        val previewed = (_uiState.value as? SkinUiState.Success)?.previewed?.skin ?: skins.selected
        val items = BusSkin.entries.filter { it.isReady }.map { skin ->
            SkinItem(
                skin = skin,
                isUnlocked = skin in skins.unlocked,
                isSelected = skin == skins.selected,
                isPreviewed = skin == previewed
            )
        }
        createState(items)?.let { _uiState.value = it }
    }

    /** Trả về null khi danh sách không có skin đang dùng hoặc đang xem trước. */
    private fun createState(items: List<SkinItem>): SkinUiState.Success? {
        val selected = items.firstOrNull { it.isSelected } ?: return null
        val previewed = items.firstOrNull { it.isPreviewed } ?: return null
        return SkinUiState.Success(items, selected.skin, previewed)
    }
}
