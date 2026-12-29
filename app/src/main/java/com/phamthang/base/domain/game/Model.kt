package com.phamthang.base.domain.game

/** Màu của xe và khách. Khách chỉ lên được xe cùng màu. */
enum class BusColor(val r: Float, val g: Float, val b: Float) {
    YELLOW(1.00f, 0.77f, 0.05f),
    PINK(0.94f, 0.16f, 0.62f),
    CYAN(0.05f, 0.80f, 0.86f),
    GREEN(0.35f, 0.78f, 0.25f)
}

enum class BusSize(val length: Float, val seats: Int) {
    SMALL(5.4f, 24),
    BIG(8.0f, 40)
}

/** Vị trí ban đầu của xe trong bãi. [angle]: 0 = lên, 90 = phải, 180 = xuống, 270 = trái. */
data class BusSpec(
    val color: BusColor,
    val size: BusSize,
    val angle: Float,
    val x: Float,
    val z: Float
)

/**
 * Một màn chơi. Khách đi theo hàng [Layout.ROW_SIZE] người cùng màu, mỗi phần tử là một hàng:
 * [ring] đứng sẵn trong vòng tròn, [leftQueue] và [rightQueue] chờ ở hai đường bên ngoài.
 */
data class Level(
    val buses: List<BusSpec>,
    val ring: List<BusColor>,
    val leftQueue: List<BusColor>,
    val rightQueue: List<BusColor>
) {
    val passengerRows: List<BusColor> get() = ring + leftQueue + rightQueue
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
    data class Crashed(val bus: Bus, val other: Bus) : GameEvent
    data class DocksFull(val bus: Bus) : GameEvent
    data class Boarded(val bus: Bus) : GameEvent
    data class BusFilled(val bus: Bus) : GameEvent
    data class DockUnlocked(val index: Int) : GameEvent
    data class DockLocked(val index: Int) : GameEvent
}
