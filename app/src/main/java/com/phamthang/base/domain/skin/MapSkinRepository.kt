package com.phamthang.base.domain.skin

interface MapSkinRepository {
    suspend fun getMaps(): Result<MapSkinCollection>

    /** Mở khóa vĩnh viễn một map. */
    suspend fun unlockMap(map: MapSkin): Result<Unit>
    suspend fun selectMap(map: MapSkin): Result<Unit>
}
