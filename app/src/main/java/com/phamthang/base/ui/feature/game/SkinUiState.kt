package com.phamthang.base.ui.feature.game

import com.phamthang.base.domain.game.BusSkin

data class SkinItem(val skin: BusSkin, val isUnlocked: Boolean, val isSelected: Boolean)

sealed interface SkinUiState {
    data object Loading : SkinUiState
    data class Success(val items: List<SkinItem>, val selected: BusSkin) : SkinUiState
}

sealed interface SkinEvent {
    data class Unlocked(val skin: BusSkin) : SkinEvent
    data class Selected(val skin: BusSkin) : SkinEvent
}
