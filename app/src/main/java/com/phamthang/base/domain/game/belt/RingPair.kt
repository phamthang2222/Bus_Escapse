package com.phamthang.base.domain.game.belt

import com.phamthang.base.domain.game.bus.BusColor

/** Một cặp khách cùng màu trên băng chuyền. [side] là đường chờ mà cặp đi ra: 0 trái, 1 phải, null là đứng sẵn. */
class RingPair(val color: BusColor, val side: Int?) {
    /** 0 = còn ở đầu đường chờ, 1 = đã vào băng chuyền. */
    var entered = if (side == null) 1f else 0f
        internal set
}
