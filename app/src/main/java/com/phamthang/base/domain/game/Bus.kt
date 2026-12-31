package com.phamthang.base.domain.game

import kotlin.math.PI
import kotlin.math.sin

/**
 * [TOWED]: đang bị kéo từ bến ra ô chờ. [WAITING]: nằm ở ô chờ. [RETURNING]: đang lùi khỏi ô chờ để chạy về bến.
 */
enum class BusState { PARKED, CRASHING, ARRIVING, DOCKED, TOWED, WAITING, RETURNING, LEAVING, GONE }

class Bus(val id: Int, val spec: BusSpec) {

    /** Màu hiện tại; skill REFRESH có thể đổi khác màu ban đầu. */
    var color = spec.color
        internal set
    val size: BusSize get() = spec.size
    var angle = spec.angle
    var x = spec.x
    var z = spec.z

    var state = BusState.PARKED
        internal set

    /** Ghế đã có người ngồi. */
    var boarded = 0
        internal set

    /** Ghế đã nhận khách, tính cả người đang chạy ra xe. */
    internal var reserved = 0
    val freeSeats: Int get() = size.seats - reserved
    val seatsLeft: Int get() = size.seats - boarded

    var dock = -1
        internal set

    /** Rung khi bị đâm hoặc khi không còn bến, giảm dần về 0. */
    var shake = 0f
        internal set

    /** Nhún khi có khách lên xe, giảm dần về 0. */
    var bounce = 0f
        internal set

    internal val parkX = x
    internal val parkZ = z

    /** Hướng đậu trong bãi; đổi ngay khi xe bắt đầu quay đầu. */
    internal var parkAngle = angle
        private set
    internal var path: Path? = null
    internal var travelled = 0f
    internal var speed = 0f
    internal var crashDistance = 0f
    internal var crashTime = 0f
    internal var crashTarget: Bus? = null
    internal var reversing = false
    internal var waited = 0f
    internal var order = 0

    private var spinTime = SPIN_TIME
    private var spinFrom = angle
    private var liftFrom = 0f

    /** Có xe khác rời bãi lúc xe này đang nảy lại sau cú đâm, nên phải chờ nảy xong mới quay. */
    internal var waitsToSpin = false

    /** Đang quay đầu tại chỗ. */
    val isSpinning: Boolean get() = spinTime < SPIN_TIME

    /** Độ cao xe nhấc lên lúc quay đầu, để không quệt vào xe bên cạnh. */
    val lift: Float
        get() {
            if (!isSpinning) return 0f
            val t = spinTime / SPIN_TIME
            return liftFrom * (1f - t) + SPIN_LIFT * sin(t * PI.toFloat())
        }

    internal fun spin() {
        liftFrom = lift
        spinFrom = angle
        spinTime = 0f
        parkAngle += 180f
    }

    internal fun updateSpin(dt: Float) {
        if (!isSpinning) return
        spinTime += dt
        if (isSpinning) {
            val t = spinTime / SPIN_TIME
            angle = spinFrom + (parkAngle - spinFrom) * t * t * (3f - 2f * t)
        } else {
            parkAngle %= 360f
            angle = parkAngle
            bounce = 1f
        }
    }

    /** Đang trên đường từ ô chờ về bến. */
    internal var isComingBack = false

    /** Còn chiếm chỗ trong bãi. */
    internal val isInLot: Boolean get() = state == BusState.PARKED || state == BusState.CRASHING

    internal val isMoving: Boolean get() = state == BusState.ARRIVING || state == BusState.LEAVING

    /** Chỗ xe chiếm trong bãi; không đổi khi xe đang nảy lại sau cú đâm. */
    fun parkedBox(forward: Float = 0f, margin: Float = 0f) = Box(
        parkX + forwardX(parkAngle) * forward,
        parkZ + forwardZ(parkAngle) * forward,
        parkAngle,
        size.width / 2 + margin,
        size.length / 2 + margin
    )

    fun box(forward: Float = 0f) = Box(
        x + forwardX(angle) * forward,
        z + forwardZ(angle) * forward,
        angle,
        size.width / 2,
        size.length / 2
    )

    private companion object {
        const val SPIN_TIME = 0.5f
        const val SPIN_LIFT = 3.4f
    }
}

/** Một cặp khách cùng màu trên băng chuyền. [side] là đường chờ mà cặp đi ra: 0 trái, 1 phải, null là đứng sẵn. */
class RingPair(val color: BusColor, val side: Int?) {
    /** 0 = còn ở đầu đường chờ, 1 = đã vào băng chuyền. */
    var entered = if (side == null) 1f else 0f
        internal set
}

/** Khách đang chạy từ băng chuyền ra xe. */
class Walker(val color: BusColor, val bus: Bus, val fromX: Float, val fromZ: Float, internal val delay: Float) {
    internal var time = 0f
    val progress: Float get() = ((time - delay) / DURATION).coerceIn(0f, 1f)

    internal companion object {
        const val DURATION = 0.42f
    }
}
