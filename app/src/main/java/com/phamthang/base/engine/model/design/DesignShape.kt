package com.phamthang.base.engine.model.design

import com.phamthang.base.domain.game.bus.BusSize
import kotlin.math.min

/**
 * Kích thước một cỡ xe trong Figma. Mọi số đo của skin tính bằng px của khung hình nhìn từ trên: ngang tính từ
 * giữa xe, cao từ mặt đất, dọc tính từ mép khung phía mũi xe.
 *
 * [artLength] và [artWidth] là cỡ khung hình, [unit] là số đơn vị sân chơi trên 1 px. Phần nằm trong ô xe là từ
 * mép mũi tới [body]; phần sau đó (như đuôi mèo) chỉ có trong hình.
 */
internal class DesignShape(
    size: BusSize,
    val artLength: Float,
    val artWidth: Float,
    val unit: Float,
    private val body: Float = artLength,
    margin: Float = 0f
) {
    /** Xe trong thiết kế dài hơn ô xe trong game nên phải co lại theo chiều dài. */
    private val squash = min(1f, size.length / ((body - margin) * unit))

    /** Vị trí dọc xe trong sân chơi của điểm cách mép khung phía mũi [s] px. */
    fun z(s: Float) = (s - body / 2) * unit * squash
    fun depth(d: Float) = d * unit * squash

    /** Đổi khoảng cách từ mép khung phía đuôi sang khoảng cách từ mũi. */
    fun tail(x: Float) = artLength - x

    companion object {
        /** Khoảng trống quanh xe trong khung hình của các skin vẽ ở khung cao 176 px. */
        private const val MARGIN = 8f

        /** Các skin vẽ theo khung cao 176 px ở xe 10 chỗ; các cỡ khác quy về cùng độ cao đó. */
        fun standard(size: BusSize) = when (size) {
            BusSize.MINI -> DesignShape(size, 295.4f, 176f, 0.0183f, margin = MARGIN)
            BusSize.SMALL -> DesignShape(size, 350f, 176f, 0.019f, margin = MARGIN)
            BusSize.BIG -> DesignShape(size, 436f, 176f, 0.0191f, margin = MARGIN)
            BusSize.TRUCK -> DesignShape(size, 356.4f, 176f, 0.0375f, margin = MARGIN)
        }

        /** Các skin vẽ theo khung cao 173 px ở xe 10 chỗ. */
        fun livery(size: BusSize) = when (size) {
            BusSize.MINI -> DesignShape(size, 303.3f, 173.3f, 0.0183f, margin = MARGIN)
            BusSize.SMALL -> DesignShape(size, 349.7f, 173.3f, 0.019f, margin = MARGIN)
            BusSize.BIG -> DesignShape(size, 413f, 173.3f, 0.0192f, margin = MARGIN)
            BusSize.TRUCK -> DesignShape(size, 335.3f, 173.3f, 0.0375f, margin = MARGIN)
        }
    }
}
