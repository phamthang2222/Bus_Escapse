package com.phamthang.base.presentation.skin

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.phamthang.base.R
import com.phamthang.base.domain.skin.MapSkin

@get:StringRes
val MapSkin.nameRes: Int
    get() = when (this) {
        MapSkin.CLASSIC -> R.string.skin_classic
        MapSkin.CITY_PARK -> R.string.map_city_park
        MapSkin.MARINA -> R.string.map_marina
        MapSkin.WINTER -> R.string.map_winter
        MapSkin.SAKURA -> R.string.map_sakura
    }

/** Ảnh sân chơi trong ô chọn map, chụp từ game. */
@get:DrawableRes
val MapSkin.imageRes: Int
    get() = when (this) {
        MapSkin.CLASSIC -> R.drawable.img_map_classic
        MapSkin.CITY_PARK -> R.drawable.img_map_city_park
        MapSkin.MARINA -> R.drawable.img_map_marina
        MapSkin.WINTER -> R.drawable.img_map_winter
        MapSkin.SAKURA -> R.drawable.img_map_sakura
    }

/** Ảnh lớn ở đầu màn hình, chụp từ game. */
@get:DrawableRes
val MapSkin.heroRes: Int
    get() = when (this) {
        MapSkin.CLASSIC -> R.drawable.img_map_hero_classic
        MapSkin.CITY_PARK -> R.drawable.img_map_hero_city_park
        MapSkin.MARINA -> R.drawable.img_map_hero_marina
        MapSkin.WINTER -> R.drawable.img_map_hero_winter
        MapSkin.SAKURA -> R.drawable.img_map_hero_sakura
    }
