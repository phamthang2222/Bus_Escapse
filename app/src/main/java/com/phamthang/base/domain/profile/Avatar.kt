package com.phamthang.base.domain.profile

/** Ảnh đại diện của người chơi, theo thứ tự hiện trong Edit Profile. [isFree] thì có sẵn, không phải mở khóa. */
enum class Avatar(val isFree: Boolean = true) {
    CONDUCTOR,
    HEADPHONES,
    SAILOR_CAT,
    PINK_BOW,
    GLASSES,
    CORGI(isFree = false),
    EXPLORER(isFree = false),
    GREEN_CAP(isFree = false)
}
