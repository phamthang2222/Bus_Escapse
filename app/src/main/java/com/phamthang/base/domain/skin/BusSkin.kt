package com.phamthang.base.domain.skin

/**
 * Dáng xe người chơi chọn được. Tên của từng mục được lưu trong máy, nên đừng đổi tên mục đã phát hành.
 *
 * [isReady]: skin đã có dáng riêng cho cả bốn loại xe nên được hiện trong màn Bus skins. Skin chưa đủ dáng
 * thì ẩn đi, nhưng người chơi đã mở vẫn không mất. Khi bật thêm skin, nhớ thêm ảnh trong BusSkinArt.kt.
 */
enum class BusSkin(val isReady: Boolean = false) {
    CLASSIC(isReady = true),
    SURF,
    ICE_CREAM,
    FIRE_TRUCK,
    SUPERCAR,
    FORMULA,
    DRIFT,
    TANK,
    ARTILLERY,
    ARMORED,
    CAT(isReady = true),
    MONSTER,
    CHERRY_BLOOM(isReady = true),
    ROYAL_EXPRESS(isReady = true),
    TRICERATOPS(isReady = true),
    FORMULA_SPRINT(isReady = true),
    ORBIT_ROCKET(isReady = true),
    STEAM_ENGINE(isReady = true),
    FIRE_RESCUE(isReady = true),
    BULLET_TRAIN(isReady = true),
    FARM_TRACTOR(isReady = true),
    CARGO_TRUCK(isReady = true),
    CITY_BUS(isReady = true)
}
