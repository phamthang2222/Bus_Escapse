package com.phamthang.base.ui.feature.home

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /** [levelNumber] là màn sẽ mở khi bấm PLAY. */
    data class Success(val levelNumber: Int) : HomeUiState
}
