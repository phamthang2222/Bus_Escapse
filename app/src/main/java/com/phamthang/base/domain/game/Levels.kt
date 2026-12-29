package com.phamthang.base.domain.game

import com.phamthang.base.domain.game.BusColor.CYAN
import com.phamthang.base.domain.game.BusColor.GREEN
import com.phamthang.base.domain.game.BusColor.PINK
import com.phamthang.base.domain.game.BusColor.YELLOW
import com.phamthang.base.domain.game.BusSize.BIG
import com.phamthang.base.domain.game.BusSize.SMALL

/**
 * Dữ liệu các màn chơi. Khách viết gọn theo hàng 4 người: "C12 Y6" là 12 hàng CYAN rồi 6 hàng YELLOW.
 * Tổng số ghế của mỗi màu phải bằng tổng số khách màu đó (LevelsTest kiểm tra điều này).
 */
object Levels {
    val all: List<Level> = listOf(
        Level(
            buses = listOf(
                bus(YELLOW, BIG, 0, 8, 27),
                bus(PINK, BIG, 180, -1, 14),
                bus(CYAN, SMALL, 0, -3, 1),
                bus(YELLOW, SMALL, 180, -12, 1),
                bus(PINK, SMALL, 270, 1, 28),
                bus(CYAN, SMALL, 180, -10, 26),
                bus(YELLOW, SMALL, 90, 5, 5)
            ),
            ring = rows("C12 Y6 P6 Y4"),
            leftQueue = rows("Y2 P9 Y1"),
            rightQueue = rows("Y3 P1 Y6")
        ),
        Level(
            buses = listOf(
                bus(YELLOW, BIG, 90, -1, 17),
                bus(PINK, BIG, 180, 5, 8),
                bus(CYAN, BIG, 90, -3, 25),
                bus(YELLOW, BIG, 0, -10, 22),
                bus(PINK, BIG, 0, 12, 8),
                bus(CYAN, SMALL, 270, 10, 30),
                bus(YELLOW, SMALL, 0, -9, 3),
                bus(PINK, SMALL, 0, -1, 2),
                bus(CYAN, SMALL, 180, 5, 23),
                bus(YELLOW, SMALL, 90, 8, 1),
                bus(PINK, SMALL, 90, 7, 16),
                bus(CYAN, SMALL, 270, 3, 30),
                bus(YELLOW, SMALL, 270, -4, 12)
            ),
            ring = rows("C12 Y16"),
            leftQueue = rows("Y6 C3 Y6 C13 P6 Y4"),
            rightQueue = rows("Y6 P26")
        ),
        Level(
            buses = listOf(
                bus(YELLOW, BIG, 315, 3, 28),
                bus(PINK, BIG, 315, 6, 5),
                bus(CYAN, BIG, 0, -7, 11),
                bus(GREEN, BIG, 90, 2, 18),
                bus(YELLOW, BIG, 0, -12, 27),
                bus(PINK, BIG, 0, -2, 10),
                bus(CYAN, SMALL, 270, -5, 0),
                bus(GREEN, SMALL, 180, 11, 19),
                bus(YELLOW, SMALL, 315, -6, 20),
                bus(PINK, SMALL, 0, -12, 16),
                bus(CYAN, SMALL, 90, 9, 25),
                bus(GREEN, SMALL, 0, -11, 2),
                bus(YELLOW, SMALL, 45, 11, 1),
                bus(PINK, SMALL, 180, -6, 28),
                bus(CYAN, SMALL, 90, 6, 12),
                bus(GREEN, SMALL, 90, 11, 30)
            ),
            ring = rows("Y6 G12 P10"),
            leftQueue = rows("P2 C12 G6 Y16 C6 G8"),
            rightQueue = rows("G2 P20 C10 Y10")
        )
    )

    private fun bus(color: BusColor, size: BusSize, angle: Int, x: Int, z: Int) =
        BusSpec(color, size, angle.toFloat(), x.toFloat(), z.toFloat())

    private fun rows(text: String): List<BusColor> = text.split(" ").flatMap { group ->
        val color = BusColor.entries.first { it.name[0] == group[0] }
        List(group.drop(1).toInt()) { color }
    }
}
