package com.phamthang.base.repository

import com.phamthang.base.domain.game.Level

interface GameRepository {
    val levelCount: Int

    /** Màn đang chơi dở, bắt đầu từ 1. */
    suspend fun getCurrentLevel(): Result<Int>
    suspend fun saveCurrentLevel(number: Int): Result<Unit>
    suspend fun getLevel(number: Int): Result<Level>
}
