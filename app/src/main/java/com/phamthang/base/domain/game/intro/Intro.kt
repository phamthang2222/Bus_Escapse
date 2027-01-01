package com.phamthang.base.domain.game.intro

/**
 * Những thứ được giới thiệu một lần, khi người chơi gặp lần đầu. Màn có nhiều thứ mới thì giới thiệu lần lượt
 * theo thứ tự này. Tên được lưu trong máy nên không đổi tên.
 */
enum class Intro {
    SMALL_BUS,
    TRUCK,
    HIDDEN_COLOR,

    /** Xe chìa khóa và rào khóa. */
    KEY,
    SPINNER,
    LINKED,
    COUNTDOWN_FENCE,
    FROZEN
}
