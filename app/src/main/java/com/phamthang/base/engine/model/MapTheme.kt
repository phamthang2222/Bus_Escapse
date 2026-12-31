package com.phamthang.base.engine.model

import com.phamthang.base.domain.skin.MapSkin

/**
 * Màu của đường và ô bến trong một bối cảnh. [backdrop] là ảnh nền trong thiết kế, vẽ thay cho gạch và bãi xe;
 * null thì sân dùng nền vẽ bằng code. [split] là độ cao (0..1 từ trên xuống) mà ảnh chia làm hai khu trên và dưới
 * đường xe chạy; null thì ảnh là một khu liền.
 */
internal class MapTheme(
    val backdrop: String? = null,
    val split: Float? = null,
    val road: String,
    val roadEdge: String,
    val roadRim: String,
    val laneMark: String,
    val island: String,
    val dock: String,
    val lockedDock: String,
    val lockedMark: String
)

private val CLASSIC = MapTheme(
    road = "6C6A7E", roadEdge = "FFFFFF", roadRim = "B9C1DE", laneMark = "A7A6B8", island = "BFE6B4",
    dock = "55546A", lockedDock = "8886A0", lockedMark = "B4B3C9"
)

private fun scene(name: String, island: String, split: Float? = null) = MapTheme(
    backdrop = "game/maps/$name.jpg", split = split,
    road = "566177", roadEdge = "FBF6E9", roadRim = "8A909C", laneMark = "D5DAE2", island = island,
    dock = "3F4A60", lockedDock = "7C879B", lockedMark = "C9D0DB"
)

private val THEMES = mapOf(
    MapSkin.CLASSIC to CLASSIC,
    MapSkin.CITY_PARK to scene("city_park", "BFE6B4", split = 0.4575f),
    MapSkin.MARINA to scene("marina", "7FD6DC"),
    MapSkin.WINTER to scene("winter", "EAF3FF"),
    MapSkin.SAKURA to scene("sakura", "FFC4DA")
)

internal val MapSkin.theme: MapTheme get() = THEMES.getValue(this)
