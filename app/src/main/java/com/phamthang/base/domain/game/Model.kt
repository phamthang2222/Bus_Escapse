package com.phamthang.base.domain.game

/** Màu của xe và khách. Khách chỉ lên được xe cùng màu. */
enum class BusColor(val r: Float, val g: Float, val b: Float) {
    YELLOW(1.00f, 0.77f, 0.05f),
    PINK(0.94f, 0.16f, 0.62f),
    CYAN(0.05f, 0.80f, 0.86f),
    GREEN(0.35f, 0.78f, 0.25f),
    ORANGE(1.00f, 0.45f, 0.08f),
    VIOLET(0.50f, 0.30f, 0.90f)
}

/** Bốn loại xe. Chữ cái đầu của tên được dùng trong levels.json nên không được trùng nhau. */
enum class BusSize(val length: Float, val seats: Int, val width: Float = Layout.BUS_WIDTH) {
    MINI(4.4f, 4),
    SMALL(5.8f, 6),
    BIG(8.0f, 10),

    /** Chỉ đỗ được ở ô lớn. */
    TRUCK(12.6f, 30, 6.4f)
}

/**
 * Xe lúc bắt đầu màn. [angle]: 0 = lên, 90 = phải, 180 = xuống, 270 = trái.
 * - [isHidden]: giấu màu cho tới khi đường trước xe trống.
 * - [frozenFor]: đóng băng cho tới khi đã chở đầy ngần ấy xe; 0 là không đóng băng.
 * - [hasKey]: rời bãi thì mở mọi rào khóa.
 * - [isSpinner]: quay 180° tại chỗ mỗi khi có xe khác rời bãi.
 * - [link]: hai xe cùng số khác 0 được nối xích, chạm một xe thì cả hai cùng đi.
 */
data class BusSpec(
    val color: BusColor,
    val size: BusSize,
    val angle: Float,
    val x: Float,
    val z: Float,
    val isHidden: Boolean = false,
    val frozenFor: Int = 0,
    val hasKey: Boolean = false,
    val isSpinner: Boolean = false,
    val link: Int = 0
)

/**
 * Hàng rào chắn đường, dài theo hướng [angle]. Mở khi đủ [openAfter] xe rời bãi;
 * [openAfter] = 0 là rào khóa, mở khi xe có chìa khóa rời bãi.
 */
data class Fence(val angle: Float, val x: Float, val z: Float, val openAfter: Int = 0) {
    internal val box = Box(x, z, angle, Layout.FENCE_WIDTH / 2, Layout.FENCE_LENGTH / 2)
}

/**
 * Một màn chơi. Khách đi theo cặp [Layout.PAIR_SIZE] người cùng màu, mỗi phần tử là một cặp:
 * [ring] đứng sẵn trên băng chuyền, [leftQueue] và [rightQueue] chờ ở hai đường bên ngoài.
 * Trong mỗi danh sách, cặp chẵn đứng làn trong và cặp lẻ đứng làn ngoài.
 * [openDocks] là số bến thường mở sẵn, [lives] là số tim, [difficulty] từ 1 tới 10.
 * Băng chuyền có hình [beltShape] và chứa nhiều nhất [beltRows] hàng, mỗi hàng 4 người.
 */
data class Level(
    val buses: List<BusSpec>,
    val ring: List<BusColor>,
    val leftQueue: List<BusColor>,
    val rightQueue: List<BusColor>,
    val fences: List<Fence> = emptyList(),
    val openDocks: Int = Layout.DOCKS_OPEN_AT_START,
    val lives: Int = 3,
    val difficulty: Int = 1,
    val beltShape: BeltShape = BeltShape.CIRCLE,
    val beltRows: Int = 18
) {
    val passengerPairs: List<BusColor> get() = ring + leftQueue + rightQueue
    val passengerCount: Int get() = passengerPairs.size * Layout.PAIR_SIZE

    /** Có Truck thì bến gồm 5 ô thường và 1 ô lớn, không thì 7 ô thường. */
    val hasTruck: Boolean = buses.any { it.size == BusSize.TRUCK }
}

enum class LoseReason { TOO_MANY_CRASHES, DOCKS_STUCK }

sealed interface GameStatus {
    data object Playing : GameStatus
    data object Won : GameStatus
    data class Lost(val reason: LoseReason) : GameStatus
}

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
