package com.phamthang.base.repository

import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.SkinCollection
import com.phamthang.base.share_pref.SharePrefApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SkinRepositoryImpl @Inject constructor(
    private val sharePrefApp: SharePrefApp
) : SkinRepository {

    override suspend fun getSkins(): Result<SkinCollection> = onIo {
        val unlocked = BusSkin.entries.filter { it == BusSkin.CLASSIC || it.name in sharePrefApp.gameSkinsUnlocked }.toSet()
        val selected = unlocked.firstOrNull { it.isReady && it.name == sharePrefApp.gameSkin } ?: BusSkin.CLASSIC
        SkinCollection(selected, unlocked)
    }

    override suspend fun unlockSkin(skin: BusSkin): Result<Unit> = onIo {
        sharePrefApp.gameSkinsUnlocked += skin.name
    }

    override suspend fun selectSkin(skin: BusSkin): Result<Unit> = onIo { sharePrefApp.gameSkin = skin.name }

    private suspend fun <T> onIo(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }
}
