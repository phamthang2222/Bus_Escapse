package com.phamthang.base.domain.game

/** Các skin người chơi đang có và skin đang dùng. */
data class SkinCollection(
    val selected: BusSkin = BusSkin.CLASSIC,
    val unlocked: Set<BusSkin> = setOf(BusSkin.CLASSIC)
)
