package com.phamthang.base.presentation.game.level

/** [CURRENT] là màn đang chơi, kể cả khi màn đó đã qua từ trước. [OPEN] là màn đã mở mà chưa qua. */
enum class LevelState { COMPLETE, CURRENT, OPEN, LOCKED }

data class LevelItem(val number: Int, val state: LevelState)

/** Trạng thái của [levelCount] màn, khi đang chơi màn [current] và đã mở tới màn [unlocked]. */
fun levelItems(levelCount: Int, current: Int, unlocked: Int): List<LevelItem> = (1..levelCount).map { number ->
    val state = when {
        number == current -> LevelState.CURRENT
        number < unlocked -> LevelState.COMPLETE
        number == unlocked -> LevelState.OPEN
        else -> LevelState.LOCKED
    }
    LevelItem(number, state)
}
