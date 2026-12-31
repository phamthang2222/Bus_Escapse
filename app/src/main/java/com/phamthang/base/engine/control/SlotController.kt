package com.phamthang.base.engine.control

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.geometry.Layout
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Tình trạng một ô bến. [index] tính từ 0, trái sang phải. [isTruckSlot] là ô lớn chỉ dành cho Truck, luôn mở. */
data class SlotState(
    val index: Int,
    val isUnlocked: Boolean,
    val hasBus: Boolean,
    val isShowIconAds: Boolean,
    val isTruckSlot: Boolean = false
)

/**
 * Các callback của ô bến. Tất cả đều chạy trên main thread nên mở dialog, quảng cáo trực tiếp được.
 * Chỉ cần override hàm muốn dùng.
 */
interface SlotListener {
    /** Mỗi lần vào màn hoặc chơi lại: các ô đã trở về mặc định của màn đó (từ 2 tới 4 ô mở sẵn). */
    fun onLevelStarted() = Unit

    /** Chạm vào một ô bến, kể cả ô đang mở. Sân chơi không tự làm gì thêm. */
    fun onSlotClick(slot: SlotState) = Unit

    /** Ô vừa được mở xong. */
    fun onSlotUnlocked(index: Int) = Unit

    /** Ô vừa bị khóa xong. */
    fun onSlotLocked(index: Int) = Unit
}

/**
 * Điều khiển ô bến từ bên ngoài sân chơi. Các hàm gọi được từ mọi luồng;
 * lệnh mở và khóa được thực hiện ở khung hình kế tiếp rồi báo về [SlotListener].
 */
class SlotController {
    var listener: SlotListener? = null

    /** Số ô của màn đang chơi: 7 ô thường, hoặc 5 ô thường và 1 ô lớn khi màn có Truck. */
    val slotCount: Int get() = states.size

    @Volatile
    private var states = List(Layout.DOCK_COUNT) {
        SlotState(it, isUnlocked = it < Layout.DOCKS_OPEN_AT_START, hasBus = false, isShowIconAds = true)
    }

    @Volatile
    private var iconAds = List(Layout.DOCK_COUNT) { true }

    /** Game có đang dừng không. */
    @Volatile
    var isPaused = false
        private set

    private val commands = ConcurrentLinkedQueue<(GameEngine) -> Unit>()
    private val eventChannel = Channel<SlotEvent>(Channel.UNLIMITED)
    internal val events: Flow<SlotEvent> = eventChannel.receiveAsFlow()

    fun getSlot(index: Int): SlotState = states[index].copy(isShowIconAds = iconAds[index])

    fun unlockSlot(index: Int) {
        commands += { it.unlockDock(index) }
    }

    fun unlockAllSlots() {
        commands += { engine -> for (index in 0 until engine.dockCount) engine.unlockDock(index) }
    }

    /** Ô lớn chỉ dành cho Truck. Ô này luôn mở, không khóa được. */
    fun isTruckSlot(index: Int): Boolean = getSlot(index).isTruckSlot

    /** Khóa một ô trống. Ô đang có xe hoặc ô lớn thì bỏ qua và không gọi [SlotListener.onSlotLocked]. */
    fun lockSlot(index: Int) {
        commands += { it.lockDock(index) }
    }

    fun isShowIconAds(index: Int): Boolean = iconAds[index]

    /** Hiện hoặc ẩn nhãn Ads của một ô. Nhãn chỉ thấy được khi ô đang khóa. Giữ nguyên khi chơi lại. */
    fun setShowIconAds(index: Int, isShow: Boolean) = synchronized(this) {
        iconAds = iconAds.toMutableList().also { it[index] = isShow }
    }

    fun setShowIconAdsForAll(isShow: Boolean) = synchronized(this) {
        iconAds = List(Layout.DOCK_COUNT) { isShow }
    }

    /** Dừng game, ví dụ khi mở dialog. Nhớ gọi [resumeGame] ở mọi nhánh. */
    fun pauseGame() {
        isPaused = true
    }

    fun resumeGame() {
        isPaused = false
    }

    // Phần dưới do sân chơi gọi

    internal fun onLevelLoaded(engine: GameEngine) {
        isPaused = false
        readStates(engine)
        eventChannel.trySend(SlotEvent.LevelStarted)
    }

    internal fun runCommands(engine: GameEngine) {
        while (true) (commands.poll() ?: break)(engine)
        readStates(engine)
    }

    internal fun click(index: Int) {
        eventChannel.trySend(SlotEvent.Clicked(getSlot(index)))
    }

    internal fun onGameEvent(event: GameEvent) {
        when (event) {
            is GameEvent.DockUnlocked -> eventChannel.trySend(SlotEvent.Unlocked(event.index))
            is GameEvent.DockLocked -> eventChannel.trySend(SlotEvent.Locked(event.index))
            else -> Unit
        }
    }

    internal fun dispatch(event: SlotEvent) {
        val listener = listener ?: return
        when (event) {
            SlotEvent.LevelStarted -> listener.onLevelStarted()
            is SlotEvent.Clicked -> listener.onSlotClick(event.slot)
            is SlotEvent.Unlocked -> listener.onSlotUnlocked(event.index)
            is SlotEvent.Locked -> listener.onSlotLocked(event.index)
        }
    }

    private fun readStates(engine: GameEngine) {
        val unchanged = states.size == engine.dockCount && states.all {
            it.isUnlocked == engine.isDockUnlocked(it.index) && it.hasBus == (engine.busAt(it.index) != null) &&
                it.isTruckSlot == engine.isTruckDock(it.index)
        }
        if (unchanged) return
        states = List(engine.dockCount) {
            SlotState(it, engine.isDockUnlocked(it), engine.busAt(it) != null, isShowIconAds(it), engine.isTruckDock(it))
        }
    }
}

internal sealed interface SlotEvent {
    data object LevelStarted : SlotEvent
    data class Clicked(val slot: SlotState) : SlotEvent
    data class Unlocked(val index: Int) : SlotEvent
    data class Locked(val index: Int) : SlotEvent
}
