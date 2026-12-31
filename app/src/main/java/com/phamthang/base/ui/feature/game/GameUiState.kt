package com.phamthang.base.ui.feature.game

import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Skill

sealed interface GameUiState {
    data object Loading : GameUiState
    data object Error : GameUiState

    /**
     * [attempt] tăng mỗi lần vào màn hoặc chơi lại, để sân chơi biết khi nào phải dựng lại.
     * [usedSkills] là các skill đã dùng trong lượt chơi này; mỗi skill dùng được một lần mỗi lượt.
     * [isGuiding]: lần đầu chơi màn 1, đang chỉ cho người chơi chạm vào một xe.
     */
    data class Success(
        val level: Level,
        val levelNumber: Int,
        val attempt: Int,
        val livesLeft: Int,
        val passengersLeft: Int,
        val isFast: Boolean,
        val isSoundOn: Boolean,
        val levelCount: Int,
        val status: GameStatus,
        val skillCounts: Map<Skill, Int> = emptyMap(),
        val usedSkills: Set<Skill> = emptySet(),
        val isAlmostLost: Boolean = false,
        val isGuiding: Boolean = false
    ) : GameUiState {
        val hasNextLevel: Boolean get() = levelNumber < levelCount

        fun skillCount(skill: Skill): Int = skillCounts[skill] ?: 0
    }
}
