package com.phamthang.base.ui.feature.game.scene

/**
 * Xe đang đậu ở bến lúc người chơi chọn xe để kéo. [outline] là đa giác lồi ôm quanh xe trên màn hình.
 * [isTowable] là false với Truck.
 */
data class TowChoice(val busId: Int, val isTowable: Boolean, val outline: List<ScreenPoint>)
