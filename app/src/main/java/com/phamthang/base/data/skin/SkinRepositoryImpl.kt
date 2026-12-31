package com.phamthang.base.data.skin

import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.domain.skin.SkinCollection
import com.phamthang.base.domain.skin.SkinRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
