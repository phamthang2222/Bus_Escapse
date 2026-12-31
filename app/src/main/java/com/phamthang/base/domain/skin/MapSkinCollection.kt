package com.phamthang.base.domain.skin

/** Các map người chơi đang có và map đang dùng. */
data class MapSkinCollection(
    val selected: MapSkin = MapSkin.CLASSIC,
    val unlocked: Set<MapSkin> = setOf(MapSkin.CLASSIC)
)
