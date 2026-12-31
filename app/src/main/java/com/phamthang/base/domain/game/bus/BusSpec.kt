package com.phamthang.base.domain.game.bus

import com.phamthang.base.domain.game.geometry.Layout

/** Màu của xe và khách. Khách chỉ lên được xe cùng màu. */
enum class BusColor(val r: Float, val g: Float, val b: Float) {
    YELLOW(1.00f, 0.77f, 0.05f),
    PINK(0.94f, 0.16f, 0.62f),
    CYAN(0.05f, 0.80f, 0.86f),
    GREEN(0.35f, 0.78f, 0.25f),
    ORANGE(1.00f, 0.45f, 0.08f),
    VIOLET(0.50f, 0.30f, 0.90f)
}

/** Bốn loại xe. Chữ cái đầu của tên được dùng trong levels.json nên không được trùng nhau. */
enum class BusSize(val length: Float, val seats: Int, val width: Float = Layout.BUS_WIDTH) {
    MINI(4.4f, 4),
    SMALL(5.8f, 6),
    BIG(8.0f, 10),

    /** Chỉ đỗ được ở ô lớn. */
    TRUCK(12.6f, 30, 6.4f)
}

/**
 * Xe lúc bắt đầu màn. [angle]: 0 = lên, 90 = phải, 180 = xuống, 270 = trái.
 * - [isHidden]: giấu màu cho tới khi đường trước xe trống.
 * - [frozenFor]: đóng băng cho tới khi đã chở đầy ngần ấy xe; 0 là không đóng băng.
 * - [hasKey]: rời bãi thì mở mọi rào khóa.
 * - [isSpinner]: quay 180° tại chỗ mỗi khi có xe khác rời bãi.
 * - [link]: hai xe cùng số khác 0 được nối xích, chạm một xe thì cả hai cùng đi.
 */
data class BusSpec(
    val color: BusColor,
    val size: BusSize,
    val angle: Float,
    val x: Float,
    val z: Float,
    val isHidden: Boolean = false,
    val frozenFor: Int = 0,
    val hasKey: Boolean = false,
    val isSpinner: Boolean = false,
    val link: Int = 0
)
