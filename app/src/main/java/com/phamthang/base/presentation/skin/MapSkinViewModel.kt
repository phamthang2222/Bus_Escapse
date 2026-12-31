package com.phamthang.base.presentation.skin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.domain.skin.MapSkinCollection
import com.phamthang.base.domain.skin.MapSkinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Map của sân chơi. Màn hình tự quyết định khi nào gọi [unlockMap], ví dụ sau khi xem quảng cáo hoặc trả xu. */
@HiltViewModel
class MapSkinViewModel @Inject constructor(
    private val mapSkinRepository: MapSkinRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<MapSkinUiState>(MapSkinUiState.Loading)
    val uiState: StateFlow<MapSkinUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<MapSkinEvent>(Channel.UNLIMITED)
    val events: Flow<MapSkinEvent> = eventChannel.receiveAsFlow()

    init {
        loadMaps()
    }

    /** Đọc lại từ máy, vì map có thể vừa được đổi ở màn hình khác. */
    fun loadMaps() {
        viewModelScope.launch { refresh() }
    }

    /** Xem trước [map], kể cả map còn khóa. Sân chơi chưa đổi. */
    fun preview(map: MapSkin) {
        val state = _uiState.value as? MapSkinUiState.Success ?: return
        val items = state.items.map { it.copy(isPreviewed = it.map == map) }
        _uiState.value = state.copy(items = items, previewed = items.first { it.isPreviewed })
    }

    /** Mở khóa vĩnh viễn [map] rồi dùng luôn map đó. */
    fun unlockMap(map: MapSkin) {
        viewModelScope.launch {
            mapSkinRepository.unlockMap(map).onSuccess {
                eventChannel.send(MapSkinEvent.Unlocked(map))
                select(map)
            }
        }
    }

    /** Dùng [map] cho sân chơi. Bỏ qua khi map còn khóa hoặc đang được dùng. */
    fun selectMap(map: MapSkin) {
        val item = (_uiState.value as? MapSkinUiState.Success)?.items?.firstOrNull { it.map == map } ?: return
        if (!item.isUnlocked || item.isSelected) return
        viewModelScope.launch { select(map) }
    }

    private suspend fun select(map: MapSkin) {
        mapSkinRepository.selectMap(map).onSuccess { eventChannel.send(MapSkinEvent.Selected(map)) }
        refresh()
    }

    private suspend fun refresh() {
        val maps = mapSkinRepository.getMaps().getOrDefault(MapSkinCollection())
        val previewed = (_uiState.value as? MapSkinUiState.Success)?.previewed?.map ?: maps.selected
        val items = MapSkin.entries.map { map ->
            MapSkinItem(
                map = map,
                isUnlocked = map in maps.unlocked,
                isSelected = map == maps.selected,
                isPreviewed = map == previewed
            )
        }
        _uiState.value = MapSkinUiState.Success(items, maps.selected, items.first { it.isPreviewed })
    }
}
