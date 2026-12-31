package com.phamthang.base.domain.game

/** Dáng xe người chơi chọn được. Tên của từng mục được lưu trong máy, nên đừng đổi tên mục đã phát hành. */
enum class BusSkin {
    CLASSIC,
    SURF,
    ICE_CREAM,
    FIRE_TRUCK,
    SUPERCAR,
    FORMULA,
    DRIFT,
    TANK,
    ARTILLERY,
    ARMORED,
    CAT,
    MONSTER;

    companion object {
        /**
         * Cho người chơi đổi skin không. Bản demo tạm tắt vì mới có CLASSIC và CAT đủ dáng cho bốn loại xe;
         * skin đã mở và đã chọn vẫn được giữ trong máy.
         */
        const val IS_CHANGEABLE = false
    }
}
