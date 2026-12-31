package com.phamthang.base.domain.game

import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.level.Fence

/** Sự kiện tức thời để phần hình ảnh tạo hiệu ứng. */
sealed interface GameEvent {
    data class Launched(val bus: Bus) : GameEvent

    /** [other] là xe bị đâm, hoặc null khi đâm vào rào. */
    data class Crashed(val bus: Bus, val other: Bus?) : GameEvent
    data class StillFrozen(val bus: Bus) : GameEvent
    data class Thawed(val bus: Bus) : GameEvent
    data class FenceOpened(val fence: Fence) : GameEvent
    data class DocksFull(val bus: Bus) : GameEvent
    data class Boarded(val bus: Bus) : GameEvent
    data class BusFilled(val bus: Bus) : GameEvent
    data class DockUnlocked(val index: Int) : GameEvent
    data class DockLocked(val index: Int) : GameEvent

    /** Skill REFRESH vừa có tác dụng; [buses] là các xe đổi màu. */
    data class Refreshed(val buses: List<Bus>) : GameEvent

    /** Skill TOW_TRUCK bắt đầu kéo xe ra ô chờ. */
    data class Towed(val bus: Bus) : GameEvent

    /** Xe bị kéo đã ra khỏi ô bến [dock], ô đó trống. */
    data class TowedOut(val bus: Bus, val dock: Int) : GameEvent

    /** Xe từ ô chờ đã về tới bến. */
    data class TowedBusReturned(val bus: Bus) : GameEvent
}
