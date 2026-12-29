package com.phamthang.base.repository

import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.SkinCollection

interface SkinRepository {
    suspend fun getSkins(): Result<SkinCollection>

    /** Mở khóa vĩnh viễn một skin. */
    suspend fun unlockSkin(skin: BusSkin): Result<Unit>
    suspend fun selectSkin(skin: BusSkin): Result<Unit>
}
