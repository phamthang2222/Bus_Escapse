package com.phamthang.base.domain.game.level

import com.phamthang.base.domain.game.geometry.Box
import com.phamthang.base.domain.game.geometry.Layout

/**
 * Hàng rào chắn đường, dài theo hướng [angle]. Mở khi đủ [openAfter] xe rời bãi;
 * [openAfter] = 0 là rào khóa, mở khi xe có chìa khóa rời bãi.
 */
data class Fence(val angle: Float, val x: Float, val z: Float, val openAfter: Int = 0) {
    internal val box = Box(x, z, angle, Layout.FENCE_WIDTH / 2, Layout.FENCE_LENGTH / 2)
}
