package com.phamthang.base.domain.game

/** Những gì skill REFRESH sẽ đổi. */
internal class RefreshPlan(val colors: Map<Bus, BusColor>, val swaps: List<Swap>) {
    val isEmpty: Boolean get() = colors.isEmpty() && swaps.isEmpty()

    /** Đổi chỗ hàng khách ở khe [slot] của vòng tròn với hàng thứ [row] của đường chờ [side]. */
    class Swap(val slot: Int, val side: Int, val row: Int)

    companion object {
        /**
         * [buses] là các xe còn cần khách, xếp theo thứ tự được phục vụ trước. [canRecolor] cho biết xe nào được đổi màu.
         *
         * 1. Hoán màu giữa các xe cùng cỡ, để số ghế mỗi màu vẫn bằng số khách. Xe đứng trước được chọn màu
         *    có nhiều khách trong vòng nhất.
         * 2. Nếu chưa xe nào đang đậu đủ khách trong vòng thì gọi thêm khách từ đường chờ cho xe thiếu ít nhất.
         */
        fun create(
            buses: List<Bus>, canRecolor: (Bus) -> Boolean, ring: Array<RingRow?>, queues: List<List<BusColor>>
        ): RefreshPlan {
            val colors = newColors(buses, canRecolor, ring)
            return RefreshPlan(colors, swaps(buses, colors, ring, queues))
        }

        private fun newColors(buses: List<Bus>, canRecolor: (Bus) -> Boolean, ring: Array<RingRow?>): Map<Bus, BusColor> {
            val (changing, fixed) = buses.partition(canRecolor)
            val waiting = BusColor.entries.associateWithTo(HashMap()) { color ->
                ring.count { it?.color == color } * Layout.ROW_SIZE -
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
            buses: List<Bus>, colors: Map<Bus, BusColor>, ring: Array<RingRow?>, queues: List<List<BusColor>>
        ): List<Swap> {
            fun colorOf(bus: Bus) = colors[bus] ?: bus.color
            fun missingRows(bus: Bus) = bus.freeSeats / Layout.ROW_SIZE - ring.count { it?.color == colorOf(bus) }

            val docked = buses.filter { it.state == BusState.DOCKED }
            if (docked.any { missingRows(it) <= 0 }) {
                // Đã có xe chắc chắn đầy; chỉ gọi thêm khách khi màu xe cũng không đổi được
                if (colors.isNotEmpty()) return emptyList()
            }
            val target = docked.filter { missingRows(it) > 0 }.minByOrNull(::missingRows)
                ?: buses.firstOrNull { missingRows(it) > 0 } ?: return emptyList()
            val wanted = colorOf(target)
            val kept = docked.mapTo(HashSet(), ::colorOf) + wanted
            // Ưu tiên hàng khách đứng gần đầu đường chờ nhất
            val rows = queues.indices.flatMap { side -> queues[side].indices.filter { queues[side][it] == wanted }.map { side to it } }
                .sortedBy { (_, row) -> row }
            val slots = ring.indices.filter { slot -> ring[slot].let { it != null && it.color !in kept } }
            return slots.zip(rows).take(missingRows(target)).map { (slot, place) -> Swap(slot, place.first, place.second) }
        }
    }
}
