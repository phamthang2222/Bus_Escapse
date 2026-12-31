package com.phamthang.base.data.skin

import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.domain.skin.MapSkinCollection
import com.phamthang.base.domain.skin.MapSkinRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MapSkinRepositoryImpl @Inject constructor(
    private val sharePrefApp: SharePrefApp
) : MapSkinRepository {

    override suspend fun getMaps(): Result<MapSkinCollection> = onIo {
        val unlocked = MapSkin.entries.filter { it == MapSkin.CLASSIC || it.name in sharePrefApp.gameMapsUnlocked }.toSet()
        val selected = unlocked.firstOrNull { it.name == sharePrefApp.gameMap } ?: MapSkin.CLASSIC
        MapSkinCollection(selected, unlocked)
    }

    override suspend fun unlockMap(map: MapSkin): Result<Unit> = onIo {
        sharePrefApp.gameMapsUnlocked += map.name
    }

    override suspend fun selectMap(map: MapSkin): Result<Unit> = onIo { sharePrefApp.gameMap = map.name }

    private suspend fun <T> onIo(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }
}
