package com.phamthang.base.engine.model

import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.engine.render.MeshBuilder

/** Họa tiết vẽ trên mặt đường. */
internal enum class Paving {
    /** Một màu trơn. */
    PLAIN,

    /** Đá lát xếp so le. */
    SLABS,

    /** Đá lát có cánh hoa rơi. */
    PETALS,

    /** Ván gỗ đóng đinh. */
    PLANKS,

    /** Vệt bánh xe trên tuyết. */
    TRACKS
}

/**
 * Màu của đường và ô bến trong một bối cảnh. [backdrop] là ảnh nền trong thiết kế, vẽ thay cho gạch và bãi xe;
 * null thì sân dùng nền vẽ bằng code. [split] là độ cao (0..1 từ trên xuống) mà ảnh chia làm hai khu trên và dưới
 * đường xe chạy; null thì ảnh là một khu liền.
 *
 * Mặt đường có họa tiết [paving] màu [pavingColor]; [edgeWidth] và [rimWidth] là khoảng nới ra của viền trong và
 * viền ngoài. [leftProp] và [rightProp] là vật trang trí ở hai khoảng trống cạnh băng chuyền, xem [PropSpot].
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
    val lockedMark: String,
    val paving: Paving = Paving.PLAIN,
    val pavingColor: String = road,
    val edgeWidth: Float = 0.4f,
    val rimWidth: Float = 0.62f,
    val leftProp: (() -> MeshBuilder)? = null,
    val rightProp: (() -> MeshBuilder)? = null
)

// Đường ở mọi bối cảnh giữ tông trầm, ít sắc để màu của khách và xe vẫn nổi rõ
private val THEMES = mapOf(
    MapSkin.CLASSIC to MapTheme(
        road = "6C6A7E", roadEdge = "FFFFFF", roadRim = "B9C1DE", laneMark = "A7A6B8", island = "BFE6B4",
        dock = "55546A", lockedDock = "8886A0", lockedMark = "B4B3C9"
    ),
    MapSkin.CITY_PARK to MapTheme(
        backdrop = "game/maps/city_park.jpg", split = 0.4575f,
        road = "7B766F", roadEdge = "F6EEDC", roadRim = "6DB548", laneMark = "E9E2D2", island = "8ED06A",
        dock = "5A554F", lockedDock = "928D85", lockedMark = "D8D3C9",
        paving = Paving.SLABS, pavingColor = "6C6760", rimWidth = 0.95f,
        leftProp = PropModels::flowerBed, rightProp = PropModels::bench
    ),
    MapSkin.MARINA to MapTheme(
        backdrop = "game/maps/marina.jpg",
        road = "86684F", roadEdge = "F7E7C4", roadRim = "B98A58", laneMark = "F1DDB4", island = "5CCBD8",
        dock = "5B4433", lockedDock = "A08268", lockedMark = "E2CDB0",
        paving = Paving.PLANKS, pavingColor = "7A5D46", rimWidth = 0.75f,
        leftProp = PropModels::beachUmbrella, rightProp = PropModels::sandCastle
    ),
    MapSkin.WINTER to MapTheme(
        backdrop = "game/maps/winter.jpg",
        road = "5F7399", roadEdge = "FFFFFF", roadRim = "DCEBFF", laneMark = "E8F2FF", island = "EAF3FF",
        dock = "445578", lockedDock = "8496B8", lockedMark = "D5E0F2",
        paving = Paving.TRACKS, pavingColor = "7C90B6", edgeWidth = 0.7f, rimWidth = 1.25f,
        leftProp = PropModels::snowman, rightProp = PropModels::giftSled
    ),
    MapSkin.SAKURA to MapTheme(
        backdrop = "game/maps/sakura.jpg",
        road = "71667C", roadEdge = "FFF3EA", roadRim = "D2483E", laneMark = "FFE3EC", island = "FFC4DA",
        dock = "524860", lockedDock = "8E839B", lockedMark = "D9CFE2",
        paving = Paving.PETALS, pavingColor = "645970", rimWidth = 0.75f,
        leftProp = PropModels::stoneLantern, rightProp = PropModels::koiPond
    )
)

internal val MapSkin.theme: MapTheme get() = THEMES.getValue(this)
