package com.phamthang.base.domain.game.intro

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.level.Fence

/** Xe hoặc rào đang có trên sân để minh họa cho một [Intro]. [count] là con số dùng trong câu thông báo. */
sealed interface IntroSubject {
    val count: Int

    data class OfBus(val bus: Bus, override val count: Int = bus.size.seats) : IntroSubject
    data class OfFence(val fence: Fence, override val count: Int = 0) : IntroSubject
}

/** Thứ minh họa cho [intro], hoặc null khi trong bãi không có, hoặc không còn. */
fun GameEngine.introSubject(intro: Intro): IntroSubject? {
    val parked = buses.filter { it.state == BusState.PARKED }
    val closed = fences.filterNot(::isOpen)
    fun first(condition: (Bus) -> Boolean) = parked.firstOrNull(condition)?.let { IntroSubject.OfBus(it) }
    return when (intro) {
        Intro.SMALL_BUS -> first { it.size == BusSize.MINI }
        Intro.TRUCK -> first { it.size == BusSize.TRUCK }
        Intro.HIDDEN_COLOR -> first(::isColorHidden)
        Intro.KEY -> if (closed.any { it.openAfter == 0 }) first { it.spec.hasKey } else null
        Intro.SPINNER -> first { it.spec.isSpinner }
        Intro.LINKED -> first { partnerOf(it) != null }
        Intro.COUNTDOWN_FENCE -> closed.filter { it.openAfter > 0 }.minByOrNull(::countdown)
            ?.let { IntroSubject.OfFence(it, countdown(it)) }
        // Xe sắp tan băng nhất, để con số trong câu là con số nhỏ nhất đang hiện trên sân
        Intro.FROZEN -> parked.filter { iceLeft(it) > 0 }.minByOrNull(::iceLeft)
            ?.let { IntroSubject.OfBus(it, iceLeft(it)) }
    }
}
