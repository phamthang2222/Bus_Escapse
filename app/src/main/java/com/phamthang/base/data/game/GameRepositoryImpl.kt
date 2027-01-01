package com.phamthang.base.data.game

import android.content.Context
import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.game.GameRepository
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.domain.game.skill.Skill
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sharePrefApp: SharePrefApp
) : GameRepository {

    private val levels: List<Level> by lazy {
        LevelJson.parse(context.assets.open(LEVELS_FILE).bufferedReader().use { it.readText() })
    }

    override suspend fun getCurrentLevel(): Result<Int> = onIo { sharePrefApp.gameLevel.coerceIn(1, levels.size) }

    override suspend fun saveCurrentLevel(number: Int): Result<Unit> = onIo { sharePrefApp.gameLevel = number }

    override suspend fun getUnlockedLevel(): Result<Int> = onIo { sharePrefApp.gameUnlockedLevel }

    override suspend fun unlockLevel(number: Int): Result<Unit> = onIo {
        sharePrefApp.gameUnlockedLevel = maxOf(sharePrefApp.gameUnlockedLevel, number)
    }

    override suspend fun getLevelCount(): Result<Int> = onIo { levels.size }

    override suspend fun getLevel(number: Int): Result<Level> = onIo { levels[number - 1] }

    override suspend fun isSoundOn(): Result<Boolean> = onIo { sharePrefApp.isGameSoundOn }

    override suspend fun setSoundOn(isOn: Boolean): Result<Unit> = onIo { sharePrefApp.isGameSoundOn = isOn }

    override suspend fun isMusicOn(): Result<Boolean> = onIo { sharePrefApp.isGameMusicOn }

    override suspend fun setMusicOn(isOn: Boolean): Result<Unit> = onIo { sharePrefApp.isGameMusicOn = isOn }

    override suspend fun isVibrationOn(): Result<Boolean> = onIo { sharePrefApp.isGameVibrationOn }

    override suspend fun setVibrationOn(isOn: Boolean): Result<Unit> = onIo { sharePrefApp.isGameVibrationOn = isOn }

    override suspend fun isGuideDone(): Result<Boolean> = onIo { sharePrefApp.isGameGuideDone }

    override suspend fun setGuideDone(): Result<Unit> = onIo { sharePrefApp.isGameGuideDone = true }

    override suspend fun getSeenIntros(): Result<Set<Intro>> = onIo {
        val names = sharePrefApp.gameIntrosSeen
        Intro.entries.filter { it.name in names }.toSet()
    }

    override suspend fun setIntroSeen(intro: Intro): Result<Unit> = onIo { sharePrefApp.gameIntrosSeen += intro.name }

    override suspend fun getSkillCounts(): Result<Map<Skill, Int>> = onIo {
        Skill.entries.associateWith { sharePrefApp.getGameSkillCount(it.name) }
    }

    override suspend fun saveSkillCount(skill: Skill, count: Int): Result<Unit> = onIo {
        sharePrefApp.setGameSkillCount(skill.name, count)
    }

    private suspend fun <T> onIo(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }

    private companion object {
        const val LEVELS_FILE = "game/levels.json"
    }
}
