package com.phamthang.base.presentation.skin

import com.phamthang.base.domain.skin.BusSkin

/** [isSelected]: xe trong game đang dùng skin này. [isPreviewed]: đang xem trước ở phần trên màn hình. */
data class SkinItem(val skin: BusSkin, val isUnlocked: Boolean, val isSelected: Boolean, val isPreviewed: Boolean)

sealed interface SkinUiState {
    data object Loading : SkinUiState

    /** [items] chỉ gồm các skin đã sẵn sàng, xem [BusSkin.isReady]. */
    data class Success(val items: List<SkinItem>, val selected: BusSkin, val previewed: SkinItem) : SkinUiState
}

sealed interface SkinEvent {
    data class Unlocked(val skin: BusSkin) : SkinEvent
    data class Selected(val skin: BusSkin) : SkinEvent
}
