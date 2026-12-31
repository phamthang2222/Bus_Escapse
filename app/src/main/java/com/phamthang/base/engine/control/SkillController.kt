package com.phamthang.base.engine.control

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.skill.Skill
import com.phamthang.base.domain.game.skill.SkillError
import com.phamthang.base.engine.scene.TowChoice
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Các callback của skill. Tất cả đều chạy trên main thread nên mở dialog, quảng cáo trực tiếp được.
 * Chỉ cần override hàm muốn dùng.
 */
interface SkillListener {
    /** Vừa bấm một skill đang dùng được. Kiểm tra lượt, quảng cáo ở đây rồi gọi [SkillController.useSkill]. */
    fun onSkillClick(skill: Skill) = Unit

    /** Skill đã có tác dụng: trừ lượt ở đây. */
    fun onSkillUsed(skill: Skill) = Unit

    /** Chưa dùng được skill, không trừ lượt. Gọi cả lúc bấm lẫn lúc dùng. */
    fun onSkillRejected(skill: Skill, error: SkillError) = Unit

    /** Xe bị kéo vừa ra khỏi bến, có thêm một ô trống. */
    fun onBusTowedOut() = Unit

    /** Xe từ ô chờ đã về tới bến. */
    fun onTowedBusReturned() = Unit
}

/**
 * Điều khiển skill từ bên ngoài sân chơi. Các hàm gọi được từ mọi luồng;
 * lệnh được thực hiện ở khung hình kế tiếp rồi báo về [SkillListener].
 */
class SkillController {
    var listener: SkillListener? = null

    private val commands = ConcurrentLinkedQueue<(GameEngine) -> Unit>()
    private val eventChannel = Channel<SkillEvent>(Channel.UNLIMITED)
    internal val events: Flow<SkillEvent> = eventChannel.receiveAsFlow()

    /** Gọi khi bấm nút skill. Sân chơi chỉ kiểm tra có dùng được không, chưa dùng. */
    fun click(skill: Skill) {
        commands += { engine -> report(skill, engine.skillError(skill), SkillEvent.Clicked(skill)) }
    }

    /** Dùng skill ngay. */
    fun useSkill(skill: Skill) {
        commands += { engine -> report(skill, engine.useSkill(skill), SkillEvent.Used(skill)) }
    }

    /** Dùng Tow Truck để kéo xe mà người chơi đã chọn, xem [TowChoice.busId]. */
    fun towBus(busId: Int) {
        commands += { engine -> report(Skill.TOW_TRUCK, engine.towBus(engine.buses[busId]), SkillEvent.Used(Skill.TOW_TRUCK)) }
    }

    // Phần dưới do sân chơi gọi

    internal fun onLevelLoaded() = commands.clear()

    internal fun runCommands(engine: GameEngine) {
        while (true) (commands.poll() ?: break)(engine)
    }

    internal fun onGameEvent(event: GameEvent) {
        when (event) {
            is GameEvent.TowedOut -> eventChannel.trySend(SkillEvent.BusTowedOut)
            is GameEvent.TowedBusReturned -> eventChannel.trySend(SkillEvent.TowedBusReturned)
            else -> Unit
        }
    }

    private fun report(skill: Skill, error: SkillError?, success: SkillEvent) {
        eventChannel.trySend(if (error == null) success else SkillEvent.Rejected(skill, error))
    }

    internal fun dispatch(event: SkillEvent) {
        val listener = listener ?: return
        when (event) {
            is SkillEvent.Clicked -> listener.onSkillClick(event.skill)
            is SkillEvent.Used -> listener.onSkillUsed(event.skill)
            is SkillEvent.Rejected -> listener.onSkillRejected(event.skill, event.error)
            SkillEvent.BusTowedOut -> listener.onBusTowedOut()
            SkillEvent.TowedBusReturned -> listener.onTowedBusReturned()
        }
    }
}

internal sealed interface SkillEvent {
    data class Clicked(val skill: Skill) : SkillEvent
    data class Used(val skill: Skill) : SkillEvent
    data class Rejected(val skill: Skill, val error: SkillError) : SkillEvent
    data object BusTowedOut : SkillEvent
    data object TowedBusReturned : SkillEvent
}
