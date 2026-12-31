package com.phamthang.base.domain.game.belt

import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor

/** Khách đang chạy từ băng chuyền ra xe. */
class Walker(val color: BusColor, val bus: Bus, val fromX: Float, val fromZ: Float, internal val delay: Float) {
    internal var time = 0f
    val progress: Float get() = ((time - delay) / DURATION).coerceIn(0f, 1f)

    internal companion object {
        const val DURATION = 0.42f
    }
}
