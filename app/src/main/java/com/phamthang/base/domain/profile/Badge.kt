package com.phamthang.base.domain.profile

/** Huy hiệu gắn cạnh ảnh đại diện, theo thứ tự hiện trong Edit Profile. [isFree] thì có sẵn, không phải mở khóa. */
enum class Badge(val isFree: Boolean = true) {
    MEDAL,
    CUP,
    STAR,
    DEPARTURE,
    PARKING,
    REVIVE(isFree = false),
    CROWN(isFree = false),
    BUS(isFree = false)
}
