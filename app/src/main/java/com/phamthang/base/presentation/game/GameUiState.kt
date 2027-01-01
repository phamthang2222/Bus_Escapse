package com.phamthang.base.presentation.game

import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.domain.game.skill.Skill

sealed interface GameUiState {
    data object Loading : GameUiState
    data object Error : GameUiState

    /**
     * [attempt] tăng mỗi lần vào màn hoặc chơi lại, để sân chơi biết khi nào phải dựng lại.
     * [usedSkills] là các skill đã dùng trong lượt chơi này; mỗi skill dùng được một lần mỗi lượt.
     * [isGuiding]: lần đầu chơi màn 1, đang chỉ cho người chơi chạm vào một xe.
     * [pendingIntros] là những loại xe và vật cản chưa được giới thiệu; sân chơi hiện từng thứ khi nó xuất hiện.
     * [unlockedLevel] là màn cao nhất đã mở; bằng số màn cộng 1 khi đã qua hết.
     * [towSelection] khác null khi người chơi đang chọn xe để kéo; lúc này sân chơi dừng.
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
        val unlockedLevel: Int,
        val status: GameStatus,
        val skillCounts: Map<Skill, Int> = emptyMap(),
        val usedSkills: Set<Skill> = emptySet(),
        val isAlmostLost: Boolean = false,
        val isGuiding: Boolean = false,
        val pendingIntros: List<Intro> = emptyList(),
        val towSelection: TowSelection? = null,
        val isMusicOn: Boolean = true,
        val isVibrationOn: Boolean = true
    ) : GameUiState {
        val hasNextLevel: Boolean get() = levelNumber < levelCount

        fun skillCount(skill: Skill): Int = skillCounts[skill] ?: 0
    }
}

/** [busId] là xe đang được chọn, null khi chưa chọn xe nào. */
data class TowSelection(val busId: Int? = null)
