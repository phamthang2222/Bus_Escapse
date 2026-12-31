package com.phamthang.base.domain.game.level

import com.phamthang.base.domain.game.belt.BeltShape
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.geometry.Layout

/**
 * Một màn chơi. Khách đi theo cặp [Layout.PAIR_SIZE] người cùng màu, mỗi phần tử là một cặp:
 * [ring] đứng sẵn trên băng chuyền, [leftQueue] và [rightQueue] chờ ở hai đường bên ngoài.
 * Trong mỗi danh sách, cặp chẵn đứng làn trong và cặp lẻ đứng làn ngoài.
 * [openDocks] là số bến thường mở sẵn, [lives] là số tim, [difficulty] từ 1 tới 10.
 * Băng chuyền có hình [beltShape] và chứa nhiều nhất [beltRows] hàng, mỗi hàng 4 người.
 */
data class Level(
    val buses: List<BusSpec>,
    val ring: List<BusColor>,
    val leftQueue: List<BusColor>,
    val rightQueue: List<BusColor>,
    val fences: List<Fence> = emptyList(),
    val openDocks: Int = Layout.DOCKS_OPEN_AT_START,
    val lives: Int = 3,
    val difficulty: Int = 1,
    val beltShape: BeltShape = BeltShape.CIRCLE,
    val beltRows: Int = 18
) {
    val passengerPairs: List<BusColor> get() = ring + leftQueue + rightQueue
    val passengerCount: Int get() = passengerPairs.size * Layout.PAIR_SIZE

    /** Có Truck thì bến gồm 5 ô thường và 1 ô lớn, không thì 7 ô thường. */
    val hasTruck: Boolean = buses.any { it.size == BusSize.TRUCK }
}
