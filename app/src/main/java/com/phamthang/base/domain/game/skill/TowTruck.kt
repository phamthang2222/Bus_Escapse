package com.phamthang.base.domain.game.skill

import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Box
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Path
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.headingOf
import kotlin.math.max
import kotlin.math.min

/**
 * Xe kéo của skill [Skill.TOW_TRUCK]. Xe kéo lùi vào móc đuôi xe đang đậu, kéo dọc làn đường ra khỏi mép phải
 * màn hình, rồi xe bị kéo ló đầu vào ô chờ. Lúc quay về bến, xe lùi ra ngoài mép rồi chạy vào theo làn đường.
 */
class TowTruck {
    private enum class Phase { IDLE, WAIT_LANE, HOOK, PULL, PARK, WAITING, BACK_OUT }

    /** Xe đang bị kéo hoặc đang nằm ở ô chờ. */
    var bus: Bus? = null
        private set

    /** Mép phải màn hình ở hàng ô bến; sân chơi cập nhật để máy nào cũng chỉ thấy đầu xe. */
    var rightEdge = DEFAULT_EDGE

    var x = 0f
        private set
    var z = 0f
        private set
    var angle = 0f
        private set

    private var phase = Phase.IDLE
    private var time = 0f
    private var path: Path? = null
    private val front = Vec()
    private val rear = Vec()

    val isVisible: Boolean get() = phase == Phase.HOOK || phase == Phase.PULL

    /** Đầu xe trong ô chờ. */
    val noseX: Float get() = max(MIN_NOSE_X, rightEdge - SHOWN_LENGTH)

    private fun hiddenX(bus: Bus) = rightEdge + bus.size.length / 2 + 1f

    private fun parkedX(bus: Bus) = noseX + bus.size.length / 2

    /** Đường xe chạy từ ngoài mép phải vào bến; khi kéo thì đi ngược lại. */
    internal fun pathToDock(bus: Bus, entryX: Float, dockX: Float) = Path(
        listOf(Vec(hiddenX(bus), Layout.LANE_Z), Vec(entryX, Layout.LANE_Z), Vec(dockX, Layout.DOCK_Z))
    )

    internal fun start(bus: Bus, path: Path) {
        this.bus = bus
        this.path = path
        bus.state = BusState.TOWED
        bus.travelled = path.length
        bus.speed = 0f
        enter(Phase.WAIT_LANE)
    }

    /** Đoạn làn đường mà xe khác không được chạy vào lúc đang kéo. */
    internal fun laneZone(): Box? {
        val bus = bus ?: return null
        if (phase != Phase.WAIT_LANE && phase != Phase.HOOK && phase != Phase.PULL) return null
        val from = bus.x - bus.size.length / 2
        val half = (hiddenX(bus) - from) / 2
        return Box(from + half, Layout.LANE_Z, 90f, Layout.BUS_WIDTH / 2, half)
    }

    /** [isLaneFree]: không còn xe nào trong [laneZone]. [isBoarding]: còn khách đang chạy ra xe bị kéo. */
    internal fun update(dt: Float, isLaneFree: () -> Boolean, isBoarding: () -> Boolean) {
        val bus = bus ?: return
        val path = path ?: return
        time += dt
        when (phase) {
            Phase.IDLE -> Unit
            Phase.WAIT_LANE -> if (!isBoarding() && (time >= MAX_WAIT || isLaneFree())) {
                enter(Phase.HOOK)
                place(path, START)
            }
            Phase.HOOK -> {
                val t = min(1f, time / HOOK_TIME)
                place(path, START + (path.length - gap(bus) - START) * t * (2f - t))
                if (t >= 1f) {
                    bus.shake = 0.6f
                    enter(Phase.PULL)
                }
            }
            Phase.PULL -> {
                bus.speed = min(PULL_SPEED, bus.speed + PULL_ACCELERATION * dt)
                bus.travelled = max(0f, bus.travelled - bus.speed * dt)
                path.place(bus, bus.travelled)
                place(path, bus.travelled - gap(bus))
                if (bus.travelled <= 0f) enter(Phase.PARK)
            }
            Phase.PARK -> {
                val t = min(1f, time / PARK_TIME)
                park(bus, hiddenX(bus) + (parkedX(bus) - hiddenX(bus)) * t * (2f - t))
                if (t >= 1f) {
                    bus.state = BusState.WAITING
                    bus.bounce = 1f
                    enter(Phase.WAITING)
                }
            }
            Phase.WAITING -> park(bus, parkedX(bus))
            Phase.BACK_OUT -> park(bus, parkedX(bus) + (hiddenX(bus) - parkedX(bus)) * min(1f, time / PARK_TIME))
        }
    }

    /** Xe bị kéo đã ra khỏi ô bến, ô đó trống. */
    internal val hasLeftDock: Boolean
        get() {
            val bus = bus ?: return false
            return phase >= Phase.PARK || (phase == Phase.PULL && bus.travelled < (path?.length ?: 0f) - DOCK_LENGTH)
        }

    internal fun backOut() = enter(Phase.BACK_OUT)

    internal val isBackedOut: Boolean get() = phase == Phase.BACK_OUT && time >= PARK_TIME

    internal fun release() {
        bus = null
        path = null
        enter(Phase.IDLE)
    }

    private fun enter(next: Phase) {
        phase = next
        time = 0f
    }

    private fun gap(bus: Bus) = bus.size.length / 2 + LENGTH / 2 + HOOK_LENGTH

    private fun park(bus: Bus, x: Float) {
        bus.x = x
        bus.z = Layout.DOCK_Z
        bus.angle = -90f
    }

    /** Xe kéo quay đuôi về phía xe bị kéo nên hướng ngược với chiều của [path]. */
    private fun place(path: Path, s: Float) {
        path.pointAt(s - LENGTH * 0.3f, front)
        path.pointAt(s + LENGTH * 0.3f, rear)
        x = (front.x + rear.x) / 2f
        z = (front.z + rear.z) / 2f
        angle = headingOf(front.x - rear.x, front.z - rear.z)
    }

    companion object {
        const val LENGTH = 4.6f

        private const val HOOK_LENGTH = 0.2f
        private const val DEFAULT_EDGE = 21f

        /** Phần đầu xe ló vào màn hình. */
        private const val SHOWN_LENGTH = 3.7f

        /** Sát mép ô bến cuối cùng. */
        private const val MIN_NOSE_X = 17f
        private const val START = -6f
        private const val MAX_WAIT = 2.5f
        private const val HOOK_TIME = 0.55f
        private const val PARK_TIME = 0.35f
        private const val PULL_SPEED = 34f
        private const val PULL_ACCELERATION = 60f
        private const val DOCK_LENGTH = 9f
    }
}
