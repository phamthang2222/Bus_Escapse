package com.phamthang.base.presentation.skin

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.phamthang.base.R
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.skin.BusSkin

@get:StringRes
val BusSkin.nameRes: Int
    get() = when (this) {
        BusSkin.CLASSIC -> R.string.skin_classic
        BusSkin.SURF -> R.string.skin_surf
        BusSkin.ICE_CREAM -> R.string.skin_ice_cream
        BusSkin.FIRE_TRUCK -> R.string.skin_fire_truck
        BusSkin.SUPERCAR -> R.string.skin_supercar
        BusSkin.FORMULA -> R.string.skin_formula
        BusSkin.DRIFT -> R.string.skin_drift
        BusSkin.TANK -> R.string.skin_tank
        BusSkin.ARTILLERY -> R.string.skin_artillery
        BusSkin.ARMORED -> R.string.skin_armored
        BusSkin.CAT -> R.string.skin_cat
        BusSkin.MONSTER -> R.string.skin_monster
    }

@get:DrawableRes
val BusSkin.imageRes: Int
    get() = when (this) {
        BusSkin.CLASSIC -> R.drawable.img_skin_classic
        BusSkin.SURF -> R.drawable.img_skin_surf
        BusSkin.ICE_CREAM -> R.drawable.img_skin_ice_cream
        BusSkin.FIRE_TRUCK -> R.drawable.img_skin_fire_truck
        BusSkin.SUPERCAR -> R.drawable.img_skin_supercar
        BusSkin.FORMULA -> R.drawable.img_skin_formula
        BusSkin.DRIFT -> R.drawable.img_skin_drift
        BusSkin.TANK -> R.drawable.img_skin_tank
        BusSkin.ARTILLERY -> R.drawable.img_skin_artillery
        BusSkin.ARMORED -> R.drawable.img_skin_armored
        BusSkin.CAT -> R.drawable.img_skin_cat
        BusSkin.MONSTER -> R.drawable.img_skin_monster
    }

/** Ảnh lớn ở đầu màn Bus skins. Skin chưa sẵn sàng thì dùng tạm ảnh của xe thường. */
@get:DrawableRes
val BusSkin.heroRes: Int
    get() = if (this == BusSkin.CAT) R.drawable.img_skin_hero_cat else R.drawable.img_skin_hero_classic

/** Ảnh xem trước của từng loại xe, chụp từ mẫu 3D trong game. */
@DrawableRes
fun BusSkin.fleetRes(size: BusSize): Int = when (this) {
    BusSkin.CAT -> when (size) {
        BusSize.MINI -> R.drawable.img_fleet_cat_4
        BusSize.SMALL -> R.drawable.img_fleet_cat_6
        BusSize.BIG -> R.drawable.img_fleet_cat_10
        BusSize.TRUCK -> R.drawable.img_fleet_cat_30
    }
    else -> when (size) {
        BusSize.MINI -> R.drawable.img_fleet_classic_4
        BusSize.SMALL -> R.drawable.img_fleet_classic_6
        BusSize.BIG -> R.drawable.img_fleet_classic_10
        BusSize.TRUCK -> R.drawable.img_fleet_classic_30
    }
}
