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
        BusSkin.CHERRY_BLOOM -> R.string.skin_cherry_bloom
        BusSkin.ROYAL_EXPRESS -> R.string.skin_royal_express
        BusSkin.TRICERATOPS -> R.string.skin_triceratops
        BusSkin.FORMULA_SPRINT -> R.string.skin_formula_sprint
        BusSkin.ORBIT_ROCKET -> R.string.skin_orbit_rocket
        BusSkin.STEAM_ENGINE -> R.string.skin_steam_engine
        BusSkin.FIRE_RESCUE -> R.string.skin_fire_rescue
        BusSkin.BULLET_TRAIN -> R.string.skin_bullet_train
        BusSkin.FARM_TRACTOR -> R.string.skin_farm_tractor
        BusSkin.CARGO_TRUCK -> R.string.skin_cargo_truck
        BusSkin.CITY_BUS -> R.string.skin_city_bus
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
        BusSkin.CHERRY_BLOOM -> R.drawable.img_skin_cherry_bloom
        BusSkin.ROYAL_EXPRESS -> R.drawable.img_skin_royal_express
        BusSkin.TRICERATOPS -> R.drawable.img_skin_triceratops
        BusSkin.FORMULA_SPRINT -> R.drawable.img_skin_formula_sprint
        BusSkin.ORBIT_ROCKET -> R.drawable.img_skin_orbit_rocket
        BusSkin.STEAM_ENGINE -> R.drawable.img_skin_steam_engine
        BusSkin.FIRE_RESCUE -> R.drawable.img_skin_fire_rescue
        BusSkin.BULLET_TRAIN -> R.drawable.img_skin_bullet_train
        BusSkin.FARM_TRACTOR -> R.drawable.img_skin_farm_tractor
        BusSkin.CARGO_TRUCK -> R.drawable.img_skin_cargo_truck
        BusSkin.CITY_BUS -> R.drawable.img_skin_city_bus
    }

/** Ảnh lớn ở đầu màn Bus skins. */
@get:DrawableRes
val BusSkin.heroRes: Int
    get() = preview.hero

/** Ảnh xem trước của từng loại xe, chụp từ mẫu 3D trong game. */
@DrawableRes
fun BusSkin.fleetRes(size: BusSize): Int = when (size) {
    BusSize.MINI -> preview.mini
    BusSize.SMALL -> preview.small
    BusSize.BIG -> preview.big
    BusSize.TRUCK -> preview.truck
}

/** Các ảnh xem trước của một skin. */
private class SkinPreview(
    @DrawableRes val hero: Int,
    @DrawableRes val mini: Int,
    @DrawableRes val small: Int,
    @DrawableRes val big: Int,
    @DrawableRes val truck: Int
)

/** Skin chưa sẵn sàng thì dùng tạm ảnh của xe thường. */
private val BusSkin.preview: SkinPreview
    get() = when (this) {
        BusSkin.CAT -> SkinPreview(
            R.drawable.img_skin_hero_cat,
            R.drawable.img_fleet_cat_4, R.drawable.img_fleet_cat_6, R.drawable.img_fleet_cat_10, R.drawable.img_fleet_cat_30
        )
        BusSkin.CHERRY_BLOOM -> SkinPreview(
            R.drawable.img_skin_hero_cherry_bloom,
            R.drawable.img_fleet_cherry_bloom_4, R.drawable.img_fleet_cherry_bloom_6, R.drawable.img_fleet_cherry_bloom_10, R.drawable.img_fleet_cherry_bloom_30
        )
        BusSkin.ROYAL_EXPRESS -> SkinPreview(
            R.drawable.img_skin_hero_royal_express,
            R.drawable.img_fleet_royal_express_4, R.drawable.img_fleet_royal_express_6, R.drawable.img_fleet_royal_express_10, R.drawable.img_fleet_royal_express_30
        )
        BusSkin.TRICERATOPS -> SkinPreview(
            R.drawable.img_skin_hero_triceratops,
            R.drawable.img_fleet_triceratops_4, R.drawable.img_fleet_triceratops_6, R.drawable.img_fleet_triceratops_10, R.drawable.img_fleet_triceratops_30
        )
        BusSkin.FORMULA_SPRINT -> SkinPreview(
            R.drawable.img_skin_hero_formula_sprint,
            R.drawable.img_fleet_formula_sprint_4, R.drawable.img_fleet_formula_sprint_6, R.drawable.img_fleet_formula_sprint_10, R.drawable.img_fleet_formula_sprint_30
        )
        BusSkin.ORBIT_ROCKET -> SkinPreview(
            R.drawable.img_skin_hero_orbit_rocket,
            R.drawable.img_fleet_orbit_rocket_4, R.drawable.img_fleet_orbit_rocket_6, R.drawable.img_fleet_orbit_rocket_10, R.drawable.img_fleet_orbit_rocket_30
        )
        BusSkin.STEAM_ENGINE -> SkinPreview(
            R.drawable.img_skin_hero_steam_engine,
            R.drawable.img_fleet_steam_engine_4, R.drawable.img_fleet_steam_engine_6, R.drawable.img_fleet_steam_engine_10, R.drawable.img_fleet_steam_engine_30
        )
        BusSkin.FIRE_RESCUE -> SkinPreview(
            R.drawable.img_skin_hero_fire_rescue,
            R.drawable.img_fleet_fire_rescue_4, R.drawable.img_fleet_fire_rescue_6, R.drawable.img_fleet_fire_rescue_10, R.drawable.img_fleet_fire_rescue_30
        )
        BusSkin.BULLET_TRAIN -> SkinPreview(
            R.drawable.img_skin_hero_bullet_train,
            R.drawable.img_fleet_bullet_train_4, R.drawable.img_fleet_bullet_train_6, R.drawable.img_fleet_bullet_train_10, R.drawable.img_fleet_bullet_train_30
        )
        BusSkin.FARM_TRACTOR -> SkinPreview(
            R.drawable.img_skin_hero_farm_tractor,
            R.drawable.img_fleet_farm_tractor_4, R.drawable.img_fleet_farm_tractor_6, R.drawable.img_fleet_farm_tractor_10, R.drawable.img_fleet_farm_tractor_30
        )
        BusSkin.CARGO_TRUCK -> SkinPreview(
            R.drawable.img_skin_hero_cargo_truck,
            R.drawable.img_fleet_cargo_truck_4, R.drawable.img_fleet_cargo_truck_6, R.drawable.img_fleet_cargo_truck_10, R.drawable.img_fleet_cargo_truck_30
        )
        BusSkin.CITY_BUS -> SkinPreview(
            R.drawable.img_skin_hero_city_bus,
            R.drawable.img_fleet_city_bus_4, R.drawable.img_fleet_city_bus_6, R.drawable.img_fleet_city_bus_10, R.drawable.img_fleet_city_bus_30
        )
        else -> SkinPreview(
            R.drawable.img_skin_hero_classic,
            R.drawable.img_fleet_classic_4, R.drawable.img_fleet_classic_6, R.drawable.img_fleet_classic_10, R.drawable.img_fleet_classic_30
        )
    }
