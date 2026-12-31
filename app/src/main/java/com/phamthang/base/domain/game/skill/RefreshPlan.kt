package com.phamthang.base.domain.game.skill

import com.phamthang.base.domain.game.belt.RingPair
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Layout

/** Những gì skill REFRESH sẽ đổi. */
internal class RefreshPlan(val colors: Map<Bus, BusColor>, val swaps: List<Swap>) {
    val isEmpty: Boolean get() = colors.isEmpty() && swaps.isEmpty()

    /** Đổi chỗ cặp khách ở khe [slot] của băng chuyền với cặp thứ [place] của hàng chờ [queue]. */
    class Swap(val slot: Int, val queue: Int, val place: Int)

    companion object {
        /**
         * [buses] là các xe còn cần khách, xếp theo thứ tự được phục vụ trước. [canRecolor] cho biết xe nào được đổi màu.
         *
         * 1. Hoán màu giữa các xe cùng cỡ, để số ghế mỗi màu vẫn bằng số khách. Xe đứng trước được chọn màu
         *    có nhiều khách trên băng nhất.
         * 2. Nếu chưa xe nào đang đậu đủ khách trên băng thì gọi thêm khách từ đường chờ cho xe thiếu ít nhất.
         */
        fun create(
            buses: List<Bus>, canRecolor: (Bus) -> Boolean, ring: Array<RingPair?>, queues: List<List<BusColor>>
        ): RefreshPlan {
            val colors = newColors(buses, canRecolor, ring)
            return RefreshPlan(colors, swaps(buses, colors, ring, queues))
        }

        private fun newColors(buses: List<Bus>, canRecolor: (Bus) -> Boolean, ring: Array<RingPair?>): Map<Bus, BusColor> {
            val (changing, fixed) = buses.partition(canRecolor)
            val waiting = BusColor.entries.associateWithTo(HashMap()) { color ->
                ring.count { it?.color == color } * Layout.PAIR_SIZE -
                    fixed.sumOf { if (it.state == BusState.DOCKED && it.color == color) it.freeSeats else 0 }
            }
            val pools = changing.groupBy({ it.size }, { it.color }).mapValues { it.value.toMutableList() }
            val result = LinkedHashMap<Bus, BusColor>()
            for (bus in changing) {
                val pool = pools.getValue(bus.size)
                val color = pool.maxBy { waiting.getValue(it) }
                pool -= color
                waiting[color] = waiting.getValue(color) - bus.size.seats
                if (color != bus.color) result[bus] = color
            }
            return result
        }

        private fun swaps(
            buses: List<Bus>, colors: Map<Bus, BusColor>, ring: Array<RingPair?>, queues: List<List<BusColor>>
        ): List<Swap> {
            fun colorOf(bus: Bus) = colors[bus] ?: bus.color
            fun missingPairs(bus: Bus) = bus.freeSeats / Layout.PAIR_SIZE - ring.count { it?.color == colorOf(bus) }

            val docked = buses.filter { it.state == BusState.DOCKED }
            if (docked.any { missingPairs(it) <= 0 }) {
                // Đã có xe chắc chắn đầy; chỉ gọi thêm khách khi màu xe cũng không đổi được
                if (colors.isNotEmpty()) return emptyList()
            }
            val target = docked.filter { missingPairs(it) > 0 }.minByOrNull(::missingPairs)
                ?: buses.firstOrNull { missingPairs(it) > 0 } ?: return emptyList()
            val wanted = colorOf(target)
            val kept = docked.mapTo(HashSet(), ::colorOf) + wanted
            // Ưu tiên cặp khách đứng gần đầu đường chờ nhất
            val waiting = queues.indices.flatMap { queue -> queues[queue].indices.filter { queues[queue][it] == wanted }.map { queue to it } }
                .sortedBy { (_, place) -> place }
            val slots = ring.indices.filter { slot -> ring[slot].let { it != null && it.color !in kept } }
            return slots.zip(waiting).take(missingPairs(target)).map { (slot, from) -> Swap(slot, from.first, from.second) }
        }
    }
}
