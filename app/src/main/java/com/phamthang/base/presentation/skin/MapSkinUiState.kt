package com.phamthang.base.presentation.skin

import com.phamthang.base.domain.skin.MapSkin

/** [isSelected]: sân chơi đang dùng map này. [isPreviewed]: đang xem trước ở phần trên màn hình. */
data class MapSkinItem(val map: MapSkin, val isUnlocked: Boolean, val isSelected: Boolean, val isPreviewed: Boolean)

sealed interface MapSkinUiState {
    data object Loading : MapSkinUiState
    data class Success(val items: List<MapSkinItem>, val selected: MapSkin, val previewed: MapSkinItem) : MapSkinUiState
}

sealed interface MapSkinEvent {
    data class Unlocked(val map: MapSkin) : MapSkinEvent
    data class Selected(val map: MapSkin) : MapSkinEvent
}
