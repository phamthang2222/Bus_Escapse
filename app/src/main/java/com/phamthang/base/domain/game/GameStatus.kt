package com.phamthang.base.domain.game

enum class LoseReason { TOO_MANY_CRASHES, DOCKS_STUCK }

sealed interface GameStatus {
    data object Playing : GameStatus
    data object Won : GameStatus
    data class Lost(val reason: LoseReason) : GameStatus
}
