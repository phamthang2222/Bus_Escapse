package com.phamthang.base.ui.feature.game.scene

import com.phamthang.base.domain.game.BusColor

/** Một điểm trên màn hình, tính bằng pixel từ góc trên trái. */
data class ScreenPoint(val x: Float, val y: Float)

/** Xe mà lớp hướng dẫn đang chỉ vào. [outline] là đa giác lồi ôm quanh xe trên màn hình. */
data class GuideTarget(val color: BusColor, val outline: List<ScreenPoint>)

/** Đa giác lồi nhỏ nhất chứa mọi điểm. */
internal fun convexHull(points: List<ScreenPoint>): List<ScreenPoint> {
    val sorted = points.distinct().sortedWith(compareBy(ScreenPoint::x, ScreenPoint::y))
    if (sorted.size < 3) return sorted
    fun half(ordered: List<ScreenPoint>): List<ScreenPoint> {
        val chain = ArrayList<ScreenPoint>()
        for (point in ordered) {
            while (chain.size >= 2 && turn(chain[chain.size - 2], chain.last(), point) <= 0f) chain.removeAt(chain.lastIndex)
            chain.add(point)
        }
        return chain.dropLast(1)
    }
    return half(sorted) + half(sorted.reversed())
}

private fun turn(a: ScreenPoint, b: ScreenPoint, c: ScreenPoint) =
    (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
