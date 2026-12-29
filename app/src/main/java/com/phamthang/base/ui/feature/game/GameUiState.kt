package com.phamthang.base.ui.feature.game

import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Level

sealed interface GameUiState {
    data object Loading : GameUiState
    data object Error : GameUiState

    /** [attempt] tăng mỗi lần vào màn hoặc chơi lại, để sân chơi biết khi nào phải dựng lại. */
    data class Success(
        val level: Level,
        val levelNumber: Int,
        val attempt: Int,
        val livesLeft: Int,
        val passengersLeft: Int,
        val isFast: Boolean,
        val isSoundOn: Boolean,
        val levelCount: Int,
        val status: GameStatus
    ) : GameUiState {
        val hasNextLevel: Boolean get() = levelNumber < levelCount
    }
}
