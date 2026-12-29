package com.phamthang.base.repository

import com.phamthang.base.share_pref.SharePrefApp
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Levels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GameRepositoryImpl @Inject constructor(
    private val sharePrefApp: SharePrefApp
) : GameRepository {

    override val levelCount: Int get() = Levels.all.size

    override suspend fun getCurrentLevel(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { sharePrefApp.gameLevel.coerceIn(1, levelCount) }
    }

    override suspend fun saveCurrentLevel(number: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { sharePrefApp.gameLevel = number }
    }

    override suspend fun getLevel(number: Int): Result<Level> = withContext(Dispatchers.IO) {
        runCatching { Levels.all[number - 1] }
    }
}
