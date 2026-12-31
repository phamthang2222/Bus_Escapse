package com.phamthang.base.domain.skin

interface SkinRepository {
    suspend fun getSkins(): Result<SkinCollection>

    /** Mở khóa vĩnh viễn một skin. */
    suspend fun unlockSkin(skin: BusSkin): Result<Unit>
    suspend fun selectSkin(skin: BusSkin): Result<Unit>
}
