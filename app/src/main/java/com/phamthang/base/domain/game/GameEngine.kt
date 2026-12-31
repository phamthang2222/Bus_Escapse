package com.phamthang.base.domain.game

import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.belt.RingPair
import com.phamthang.base.domain.game.belt.Walker
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Box
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Path
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.forwardX
import com.phamthang.base.domain.game.geometry.forwardZ
import com.phamthang.base.domain.game.level.Fence
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.domain.game.skill.RefreshPlan
import com.phamthang.base.domain.game.skill.Skill
import com.phamthang.base.domain.game.skill.SkillError
import com.phamthang.base.domain.game.skill.TowTruck
import kotlin.math.abs
import kotlin.math.min

/**
 * Luật chơi, không phụ thuộc Android hay đồ họa.
 *
 * - Chạm vào xe: đường trước mặt trống thì xe chạy ra bến, vướng xe khác hoặc rào thì đâm và mất một tim.
 * - Xe đổi hướng quay 180° tại chỗ mỗi khi người chơi cho xe khác rời bãi.
 * - Hai xe nối xích chỉ đi cùng nhau: cần cả hai đường trống và hai ô bến trống.
 * - Xe đóng băng chưa chạy được; băng tan khi đã chở đầy đủ số xe.
 * - Truck chỉ đỗ được ở ô lớn, các xe khác chỉ đỗ được ở ô thường.
 * - Băng chuyền quay theo chiều kim đồng hồ. Cặp khách đi ngang cửa ở đáy băng sẽ lên xe cùng màu đang đậu.
 * - Chỗ trống trên băng được khách từ hai đường chờ vào lấp, làn nào vào làn đó.
 * - Ba skill trong [Skill]: đổi màu xe, lấp đầy xe đang đậu, kéo một xe ra ô chờ.
 * - Thắng: mọi xe đã rời đi và mọi khách đã được chở.
 * - Thua: đâm hết số tim của màn, hoặc không xe nào ra bến được nữa mà khách trên băng cũng không lên được xe.
 */
class GameEngine(private val level: Level) {
    val buses: List<Bus> = level.buses.mapIndexed { i, s -> Bus(i, s) }

    private val partners = buses.map { bus -> buses.firstOrNull { it !== bus && it.spec.link != 0 && it.spec.link == bus.spec.link } }

    val belt = Belt(level.beltShape, level.beltRows)

    /** Các cặp khách trên băng: khe chẵn ở làn trong, khe lẻ ở làn ngoài của cùng một hàng. */
    val ring = arrayOfNulls<RingPair>(level.beltRows * Layout.PAIRS_PER_ROW)

    /** Băng đã quay được bao nhiêu hàng. */
    private var ringRotation = 0f

    /** Bốn hàng chờ, xem [queueIndex]. */
    private val queues = listOf(level.leftQueue, level.rightQueue).flatMap { side ->
        List(Layout.PAIRS_PER_ROW) { lane -> ArrayDeque(side.filterIndexed { i, _ -> i % Layout.PAIRS_PER_ROW == lane }) }
    }

    /** Số hàng mà mỗi hàng chờ còn phải dồn lên, giảm dần về 0. */
    private val queueLag = FloatArray(queues.size)

    val walkers = ArrayList<Walker>()
    private val docks = arrayOfNulls<Bus>(Layout.dockCount(level.hasTruck))
    private val unlocked = BooleanArray(docks.size) { it < level.openDocks || isTruckDock(it) }

    var status: GameStatus = GameStatus.Playing
        private set
    var crashes = 0
        private set
    var passengersLeft = level.passengerCount
        private set

    /** Số xe đã rời bãi và số xe đã chở đầy khách. */
    private var departed = 0
    private var filled = 0
    private var keyUsed = false

    /** Xe nào đang có đường trống phía trước. Chỉ đổi khi có xe rời bãi nên được tính sẵn. */
    private var clearPaths: BooleanArray? = null

    private val events = ArrayList<GameEvent>()
    private var stuckTime = 0f

    /** Số giây kẹt liên tục trước khi thua. */
    var stuckDelay = STUCK_DELAY

    /** Đã kẹt và sắp thua nếu người chơi không mở thêm bến hay dùng skill. */
    val isAlmostLost: Boolean get() = status == GameStatus.Playing && stuckTime >= STUCK_WARNING
    private var nextOrder = 0
    private val tmp = Vec()

    init {
        require(level.ring.size <= ring.size) { "Băng chuyền chỉ chứa ${ring.size} cặp" }
        level.ring.forEachIndexed { i, color -> ring[i] = RingPair(color, side = null) }
    }

    val dockCount: Int get() = docks.size

    /** Ô lớn dành riêng cho Truck, luôn mở. */
    fun isTruckDock(index: Int) = level.hasTruck && index == Layout.TRUCK_DOCK
    fun isDockUnlocked(index: Int) = unlocked[index]
    fun dockX(index: Int) = Layout.dockX(index, level.hasTruck)
    fun dockZ(index: Int) = Layout.dockZ(index, level.hasTruck)

    /** Khách chờ ở đường [side] (0 trái, 1 phải), làn [lane] (0 trong, 1 ngoài). */
    fun queue(side: Int, lane: Int): List<BusColor> = queues[queueIndex(side, lane)]
    fun queueLag(side: Int, lane: Int) = queueLag[queueIndex(side, lane)]
    private fun queueIndex(side: Int, lane: Int) = side * Layout.PAIRS_PER_ROW + lane

    /** Vị trí của khe [slot] trên băng, tính bằng hàng kể từ cửa. */
    fun slotRow(slot: Int) = slot / Layout.PAIRS_PER_ROW + 0.5f - ringRotation
    fun slotLane(slot: Int) = slot % Layout.PAIRS_PER_ROW

    /** Lấy các sự kiện mới và xóa khỏi hàng đợi. */
    fun drainEvents(consumer: (GameEvent) -> Unit) {
        for (i in events.indices) consumer(events[i])
        events.clear()
    }

    /** Xe đang chiếm bến: đang chạy vào, đang đậu hoặc chưa lùi ra xong. */
    fun busAt(index: Int): Bus? = docks[index]

    fun unlockDock(index: Int): Boolean {
        if (status != GameStatus.Playing || index !in docks.indices || unlocked[index]) return false
        unlocked[index] = true
        events += GameEvent.DockUnlocked(index)
        return true
    }

    /** Khóa lại một bến trống. Trả về false khi bến có xe, đã khóa sẵn, là ô lớn, hoặc ván đã kết thúc. */
    fun lockDock(index: Int): Boolean {
        if (status != GameStatus.Playing || index !in docks.indices || isTruckDock(index)) return false
        if (!unlocked[index] || docks[index] != null) return false
        unlocked[index] = false
        events += GameEvent.DockLocked(index)
        return true
    }

    fun tapBus(bus: Bus) {
        if (status != GameStatus.Playing) return
        if (bus.state == BusState.WAITING) returnFromWaitingSlot(bus)
        val group = listOfNotNull(bus, partnerOf(bus))
        if (group.any { it.state != BusState.PARKED || it.isSpinning }) return
        if (group.any { iceLeft(it) > 0 }) {
            group.forEach { it.shake = 1f }
            events += GameEvent.StillFrozen(bus)
            return
        }
        for (one in group) {
            val hit = firstHit(one) ?: continue
            // Chỉ một xe lao ra đâm, xe kia bị xích giật nhẹ
            (group - one).forEach { it.shake = CHAIN_SHAKE }
            crash(one, hit)
            return
        }
        if (!hasRoomFor(group)) {
            group.forEach { it.shake = 1f }
            events += GameEvent.DocksFull(bus)
            return
        }
        group.forEach(::launch)
        leaveLot(group)
    }

    /** Xe đang nối xích với [bus]; null khi không có, hoặc cặp xe đã rời bãi. */
    fun partnerOf(bus: Bus): Bus? = partners[bus.id]?.takeIf { it.isInLot }

    private fun crash(bus: Bus, hit: Hit) {
        bus.state = BusState.CRASHING
        bus.crashTarget = hit.bus
        bus.crashDistance = hit.distance
        bus.crashTime = 0f
    }

    private fun launch(bus: Bus) {
        val dock = freeDock(bus) ?: return
        docks[dock] = bus
        bus.dock = dock
        bus.state = BusState.ARRIVING
        bus.path = arrivalPath(bus, dock)
        bus.travelled = 0f
        bus.speed = 0f
        bus.order = nextOrder++
        events += GameEvent.Launched(bus)
    }

    /** Ô bến trống đầu tiên; hết ô thì [bus] rung lên báo không chạy được. */
    private fun freeDock(bus: Bus): Int? {
        val dock = docks.indices.firstOrNull { isDockFree(it, bus) }
        if (dock == null) {
            bus.shake = 1f
            events += GameEvent.DocksFull(bus)
        }
        return dock
    }

    /** Ô [index] đang mở, trống và đúng loại cho [bus]. */
    private fun isDockFree(index: Int, bus: Bus) =
        unlocked[index] && docks[index] == null && isTruckDock(index) == (bus.size == BusSize.TRUCK)

    /** Bến còn đủ ô cho mọi xe trong [group]; các xe trong nhóm luôn đỗ cùng loại ô. */
    private fun hasRoomFor(group: List<Bus>) = docks.indices.count { isDockFree(it, group.first()) } >= group.size

    /** Có đủ ô trống để [bus], cùng xe nối xích với nó nếu có, ra bến. */
    fun hasRoomFor(bus: Bus) = hasRoomFor(listOfNotNull(bus, partnerOf(bus)))

    /** Xe nên chạm trước để làm mẫu: chạy ra được ngay và có nhiều khách cùng màu trên băng chuyền nhất. */
    fun suggestedBus(): Bus? = buses
        .filter { it.state == BusState.PARKED && iceLeft(it) == 0 && !isBlocked(it) && hasRoomFor(it) }
        .maxByOrNull { bus -> ring.count { it?.color == bus.color } }

    private fun leaveLot(group: List<Bus>) {
        val closed = level.fences.filterNot(::isOpen)
        departed += group.size
        if (group.any { it.spec.hasKey }) keyUsed = true
        // Cặp xe nối xích đi cùng lúc nên chỉ làm xe đổi hướng quay một lần
        for (bus in buses) if (bus.spec.isSpinner && bus.isInLot) {
            if (bus.state == BusState.PARKED) bus.spin() else bus.waitsToSpin = !bus.waitsToSpin
        }
        clearPaths = null
        closed.filter(::isOpen).forEach { events += GameEvent.FenceOpened(it) }
    }

    val fences: List<Fence> get() = level.fences

    fun isOpen(fence: Fence) = if (fence.openAfter == 0) keyUsed else departed >= fence.openAfter

    /** Số xe còn phải rời bãi trước khi rào đếm ngược mở. */
    fun countdown(fence: Fence) = (fence.openAfter - departed).coerceAtLeast(0)

    /** Số xe còn phải chở đầy trước khi [bus] tan băng; 0 là chạy được. */
    fun iceLeft(bus: Bus) = if (bus.isInLot) (bus.spec.frozenFor - filled).coerceAtLeast(0) else 0

    fun isColorHidden(bus: Bus) =
        bus.spec.isHidden && bus.isInLot && isBlocked(bus)

    /** Xe, hoặc xe nối xích với nó, bị xe khác hay rào chắn trước mặt. Không tính băng. */
    fun isBlocked(bus: Bus): Boolean {
        val clear = clearPaths ?: BooleanArray(buses.size) { firstHit(buses[it]) == null }.also { clearPaths = it }
        return !clear[bus.id] || partnerOf(bus)?.let { !clear[it.id] } == true
    }

    private class Hit(val bus: Bus?, val distance: Float)

    /** Xe hoặc rào đầu tiên nằm trên đường chạy thẳng. */
    private fun firstHit(bus: Bus): Hit? {
        // Cả dải đường xe sẽ quét qua; vật nào nằm ngoài dải này thì khỏi xét từng bước
        val sweep = Box(
            bus.parkX + forwardX(bus.parkAngle) * MAX_LOT_TRAVEL / 2, bus.parkZ + forwardZ(bus.parkAngle) * MAX_LOT_TRAVEL / 2,
            bus.parkAngle, bus.size.width / 2, bus.size.length / 2 + MAX_LOT_TRAVEL / 2 + HIT_STEP
        )
        val others = buses.filter { it !== bus && it.isInLot }
            .map { it to it.parkedBox() }
            .filter { (_, box) -> box.overlaps(sweep) }
        val closed = level.fences.filter { !isOpen(it) && it.box.overlaps(sweep) }
        if (others.isEmpty() && closed.isEmpty()) return null
        var forward = 0f
        while (forward < MAX_LOT_TRAVEL) {
            forward += HIT_STEP
            val box = bus.parkedBox(forward)
            others.firstOrNull { (_, other) -> other.overlaps(box) }?.let { (other, _) -> return Hit(other, forward) }
            if (closed.any { it.box.overlaps(box) }) return Hit(null, forward)
        }
        return null
    }

    private fun arrivalPath(bus: Bus, dock: Int): Path {
        val fx = forwardX(bus.parkAngle)
        val fz = forwardZ(bus.parkAngle)
        val toSide = if (abs(fx) > 0.01f) ((if (fx > 0) Layout.LANE_X else -Layout.LANE_X) - bus.x) / fx else Float.MAX_VALUE
        val toEnd = if (abs(fz) > 0.01f) ((if (fz > 0) Layout.LANE_BOTTOM else Layout.LANE_Z) - bus.z) / fz else Float.MAX_VALUE
        val exit = min(toSide, toEnd)
        val ex = bus.x + fx * exit
        val ez = bus.z + fz * exit

        val corners = arrayListOf(Vec(bus.x, bus.z), Vec(ex, ez))
        if (toSide < toEnd) {
            corners += Vec(ex, Layout.LANE_Z)
        } else if (fz > 0) {
            val side = if (ex >= 0) Layout.LANE_X else -Layout.LANE_X
            corners += Vec(side, Layout.LANE_BOTTOM)
            corners += Vec(side, Layout.LANE_Z)
        }
        corners += Vec(dockEntryX(dock), Layout.LANE_Z)
        corners += Vec(dockX(dock), dockZ(dock))
        return Path(corners)
    }

    /** Điểm trên làn đường, thẳng hàng với bến đậu nghiêng. */
    private fun dockEntryX(dock: Int): Float {
        val back = (Layout.LANE_Z - dockZ(dock)) / forwardZ(Layout.DOCK_ANGLE)
        return dockX(dock) + forwardX(Layout.DOCK_ANGLE) * back
    }

    /** Đường rời bến: xe lùi về làn đường rồi chạy sang trái. Đường này được đi ngược khi lùi. */
    private fun leavingPath(dock: Int): Path {
        val entry = dockEntryX(dock)
        return Path(
            listOf(
                Vec(entry + REVERSE_ROOM, Layout.LANE_Z),
                Vec(entry, Layout.LANE_Z),
                Vec(dockX(dock), dockZ(dock))
            )
        )
    }

    fun update(delta: Float) {
        var left = delta
        while (left > 0f) {
            val step = min(left, MAX_STEP)
            step(step)
            left -= step
        }
    }

    private fun step(dt: Float) {
        for (bus in buses) updateBus(bus, dt)
        updateTowTruck(dt)
        for (i in queueLag.indices) queueLag[i] = (queueLag[i] - QUEUE_SPEED * dt).coerceAtLeast(0f)
        rotateRing(dt)
        updateWalkers(dt)
        if (status == GameStatus.Playing) checkEnd(dt)
    }

    private fun updateBus(bus: Bus, dt: Float) {
        bus.shake = (bus.shake - dt * 2.5f).coerceAtLeast(0f)
        bus.bounce = (bus.bounce - dt * 6f).coerceAtLeast(0f)
        bus.updateSpin(dt)
        when (bus.state) {
            BusState.CRASHING -> updateCrash(bus, dt)
            BusState.ARRIVING -> drive(bus, dt) { dock(bus) }
            BusState.LEAVING -> updateLeaving(bus, dt)
            else -> Unit
        }
    }

    private fun updateCrash(bus: Bus, dt: Float) {
        val before = bus.crashTime
        val toHit = 0.12f + bus.crashDistance / CRASH_SPEED
        bus.crashTime += dt
        val t = bus.crashTime
        val moved = when {
            t < toHit -> bus.crashDistance * (t / toHit) * (t / toHit)
            else -> bus.crashDistance * (1f - ((t - toHit) / CRASH_RETURN).coerceAtMost(1f))
        }
        bus.x = bus.parkX + forwardX(bus.parkAngle) * moved
        bus.z = bus.parkZ + forwardZ(bus.parkAngle) * moved
        if (before < toHit && t >= toHit) {
            bus.crashTarget?.shake = 1f
            events += GameEvent.Crashed(bus, bus.crashTarget)
            crashes++
            if (status == GameStatus.Playing && crashes >= level.lives) {
                status = GameStatus.Lost(LoseReason.TOO_MANY_CRASHES)
            }
        }
        if (t >= toHit + CRASH_RETURN) {
            bus.state = BusState.PARKED
            if (bus.waitsToSpin) {
                bus.waitsToSpin = false
                bus.spin()
                clearPaths = null
            }
        }
    }

    private inline fun drive(bus: Bus, dt: Float, onEnd: () -> Unit) {
        val path = bus.path ?: return
        val remaining = path.length - bus.travelled
        val target = if (mustWait(bus, dt)) 0f else min(DRIVE_SPEED, 5f + remaining * 5f)
        bus.speed = if (target < bus.speed) target else min(target, bus.speed + ACCELERATION * dt)
        bus.travelled = min(path.length, bus.travelled + bus.speed * dt)
        path.place(bus, bus.travelled)
        if (bus.travelled >= path.length - 0.01f) onEnd()
    }

    /**
     * Xe dừng khi phía trước có xe khác. Hai xe cùng chắn nhau thì xe xuất phát trước được đi.
     * Chờ quá [MAX_WAIT] thì cứ đi để không bao giờ kẹt cả đoàn.
     */
    private fun mustWait(bus: Bus, dt: Float): Boolean {
        val ahead = bus.box(LOOK_AHEAD)
        // Nhường hẳn làn đường cho xe kéo, trừ khi đã ở trong đó
        if (towTruck.laneZone()?.let { it.overlaps(ahead) && !it.overlaps(bus.box()) } == true) return true
        val blocked = buses.any { other ->
            when {
                other === bus -> false
                other.state == BusState.LEAVING ->
                    other.box().overlaps(ahead) || (other.reversing && reverseZone(other).overlaps(ahead))
                other.state == BusState.ARRIVING -> other.box().overlaps(ahead) &&
                    !(bus.order < other.order && other.box(LOOK_AHEAD).overlaps(bus.box()))
                else -> false
            }
        }
        bus.waited = if (blocked) bus.waited + dt else (bus.waited - dt).coerceIn(0f, MAX_WAIT)
        return blocked && bus.waited < MAX_WAIT
    }

    /** Hai xe cùng muốn lùi ra một chỗ: xe đã bắt đầu lùi, hoặc đầy khách trước, được đi trước. */
    private fun reversesFirst(other: Bus, bus: Bus, zone: Box): Boolean =
        other.reversing && reverseZone(other).overlaps(zone) &&
            (other.travelled < (other.path?.length ?: 0f) || other.crashTime > bus.crashTime ||
                (other.crashTime == bus.crashTime && other.id < bus.id))

    /** Khoảng làn đường mà xe rời bến cần khi lùi ra. */
    private fun reverseZone(bus: Bus) = Box(
        dockEntryX(bus.dock) + REVERSE_ROOM / 2, Layout.LANE_Z, 90f, bus.size.width / 2, bus.size.length / 2 + 1f
    )

    private fun dock(bus: Bus) {
        bus.state = BusState.DOCKED
        bus.speed = 0f
        bus.bounce = 1f
        if (bus.isComingBack) {
            bus.isComingBack = false
            events += GameEvent.TowedBusReturned(bus)
        }
    }

    private fun updateLeaving(bus: Bus, dt: Float) {
        bus.crashTime += dt
        if (bus.crashTime < FILLED_PAUSE) return
        val path = bus.path ?: return
        if (bus.reversing) {
            if (bus.travelled == path.length && towTruck.laneZone()?.overlaps(reverseZone(bus)) == true) return
            if (bus.travelled == path.length && bus.waited < MAX_WAIT) {
                val zone = reverseZone(bus)
                if (buses.any { it !== bus && it.isMoving && (it.box().overlaps(zone) || reversesFirst(it, bus, zone)) }) {
                    bus.waited += dt
                    return
                }
            }
            bus.speed = min(REVERSE_SPEED, bus.speed + ACCELERATION * dt)
            bus.travelled -= bus.speed * dt
            path.place(bus, bus.travelled)
            if (bus.travelled <= 2.5f) {
                bus.reversing = false
                docks[bus.dock] = null
                bus.speed = 0f
            }
        } else {
            bus.speed = min(DRIVE_SPEED, bus.speed + ACCELERATION * dt)
            bus.x -= bus.speed * dt
            bus.angle = -90f
            bus.z = Layout.LANE_Z
            if (bus.x < -EXIT_X) bus.state = BusState.GONE
        }
    }

    private fun rotateRing(dt: Float) {
        val turn = RING_SPEED * dt
        for (slot in ring.indices) {
            val row = slotRow(slot)
            val pair = ring[slot]
            if (pair != null) {
                pair.entered = min(1f, pair.entered + dt / ENTER_TIME)
                if (pair.entered >= 1f && crosses(row, turn, 0f)) board(slot, pair)
            } else {
                if (crosses(row, turn, belt.leftEntry)) enter(slot, 0)
                else if (crosses(row, turn, belt.rightEntry)) enter(slot, 1)
            }
        }
        ringRotation = (ringRotation + turn) % belt.rows
    }

    /** Băng quay làm [row] giảm dần; đúng khi khe vừa đi qua [target] trong bước này. */
    private fun crosses(row: Float, turn: Float, target: Float): Boolean {
        // Cộng trừ thay cho phép chia lấy dư: hàm này chạy hàng chục lần mỗi bước
        var ahead = row - target
        while (ahead < 0f) ahead += belt.rows
        while (ahead >= belt.rows) ahead -= belt.rows
        return ahead < turn
    }

    private fun enter(slot: Int, side: Int) {
        val index = queueIndex(side, slotLane(slot))
        if (queues[index].isEmpty() || queueLag[index] > 0.35f) return
        ring[slot] = RingPair(queues[index].removeFirst(), side)
        queueLag[index] += 1f
    }

    private fun board(slot: Int, pair: RingPair) {
        if (status != GameStatus.Playing) return
        val bus = buses.filter { it.state == BusState.DOCKED && it.color == pair.color && it.freeSeats > 0 }
            .minByOrNull { it.order } ?: return
        ring[slot] = null
        send(bus) { seat -> belt.place(0f, slotLane(slot), seat, tmp) }
    }

    /** Cho một cặp khách chạy ra xe. [placeSeat] đặt [tmp] vào chỗ đang đứng của từng người. */
    private inline fun send(bus: Bus, delay: Float = 0f, placeSeat: (Int) -> Unit) {
        bus.reserved += Layout.PAIR_SIZE
        for (seat in 0 until Layout.PAIR_SIZE) {
            placeSeat(seat)
            walkers += Walker(bus.color, bus, tmp.x, tmp.z, delay + (Layout.PAIR_SIZE - 1 - seat) * 0.06f)
        }
    }

    // region Skill

    val towTruck = TowTruck()

    /** Lý do chưa dùng được [skill] lúc này, hoặc null khi dùng được. */
    fun skillError(skill: Skill): SkillError? = when {
        status != GameStatus.Playing -> SkillError.GAME_ENDED
        skill == Skill.REFRESH -> SkillError.NOTHING_TO_REFRESH.takeIf { refreshPlan().isEmpty }
        skill == Skill.TOW_TRUCK && towTruck.bus != null -> SkillError.WAITING_SLOT_BUSY
        busesWithSeats().isEmpty() -> SkillError.NO_DOCKED_BUS
        skill == Skill.TOW_TRUCK -> SkillError.ONLY_TRUCK_DOCKED.takeIf { towableBuses().isEmpty() }
        else -> null
    }

    /** Dùng [skill] ngay. Trả về lý do khi không dùng được, null khi đã có tác dụng. */
    fun useSkill(skill: Skill): SkillError? {
        skillError(skill)?.let { return it }
        when (skill) {
            Skill.REFRESH -> refresh()
            Skill.CLEAR -> clearDocks()
            Skill.TOW_TRUCK -> suggestedTow()?.let(::tow)
        }
        return null
    }

    /** Dùng Tow Truck để kéo đúng xe [bus] mà người chơi chọn. */
    fun towBus(bus: Bus): SkillError? {
        skillError(Skill.TOW_TRUCK)?.let { return it }
        if (!canTow(bus)) return SkillError.BUS_NOT_TOWABLE
        tow(bus)
        return null
    }

    /** Truck to hơn ô chờ nên không kéo được. */
    fun canTow(bus: Bus) = bus.size != BusSize.TRUCK && bus in busesWithSeats()

    private fun refresh() {
        val plan = refreshPlan()
        plan.colors.forEach { (bus, color) -> bus.color = color }
        for (swap in plan.swaps) {
            val pair = ring[swap.slot] ?: continue
            ring[swap.slot] = RingPair(queues[swap.queue][swap.place], pair.side).also { it.entered = pair.entered }
            queues[swap.queue][swap.place] = pair.color
        }
        events += GameEvent.Refreshed(plan.colors.keys.toList())
    }

    /** Xe đang đậu được phục vụ trước, rồi tới xe có đường trống. */
    private fun refreshPlan(): RefreshPlan {
        val targets = busesWithSeats() +
            buses.filter { it.isInLot }.sortedBy { if (iceLeft(it) == 0 && !isBlocked(it)) 0 else 1 }
        return RefreshPlan.create(targets, { it.state != BusState.CRASHING && it.reserved == 0 }, ring, queues)
    }

    /** Xe đang đậu ở bến và còn chờ khách. */
    fun busesWithSeats(): List<Bus> = docks.filterNotNull().filter { it.state == BusState.DOCKED && it.freeSeats > 0 }

    private fun towableBuses() = busesWithSeats().filter(::canTow)

    /** Lấy khách cùng màu trên băng chuyền trước, rồi tới hai đường chờ, cho tới khi đầy mọi xe đang đậu. */
    private fun clearDocks() {
        var pairs = 0
        for (bus in busesWithSeats()) {
            while (bus.freeSeats > 0) {
                val delay = pairs++ * CLEAR_PAIR_DELAY
                if (!sendFromRing(bus, delay) && !sendFromQueue(bus, delay)) break
            }
        }
    }

    private fun sendFromRing(bus: Bus, delay: Float): Boolean {
        val slot = ring.indexOfFirst { it?.color == bus.color }
        if (slot < 0) return false
        ring[slot] = null
        send(bus, delay) { seat -> belt.place(slotRow(slot), slotLane(slot), seat, tmp) }
        return true
    }

    private fun sendFromQueue(bus: Bus, delay: Float): Boolean {
        val index = queues.indices.filter { bus.color in queues[it] }.minByOrNull { queues[it].indexOf(bus.color) } ?: return false
        val place = queues[index].indexOf(bus.color)
        queues[index].removeAt(place)
        val side = index / Layout.PAIRS_PER_ROW
        val lane = index % Layout.PAIRS_PER_ROW
        send(bus, delay) { seat -> belt.placeInQueue(side, place.toFloat(), lane, seat, tmp) }
        return true
    }

    /** Khi không ai chọn xe: xe đang có ít khách cùng màu trên băng nhất. */
    private fun suggestedTow() = towableBuses().minByOrNull { bus -> ring.count { it?.color == bus.color } }

    private fun tow(bus: Bus) {
        towTruck.start(bus, towTruck.pathToDock(bus, dockEntryX(bus.dock), dockX(bus.dock)))
        events += GameEvent.Towed(bus)
    }

    private fun updateTowTruck(dt: Float) {
        val bus = towTruck.bus ?: return
        towTruck.update(
            dt,
            isLaneFree = { towTruck.laneZone()?.let { zone -> buses.none { it.isMoving && it.box().overlaps(zone) } } ?: true },
            isBoarding = { walkers.any { it.bus === bus } }
        )
        if (bus.state == BusState.RETURNING) {
            if (!towTruck.isBackedOut) return
            bus.state = BusState.ARRIVING
            bus.path = towTruck.pathToDock(bus, dockEntryX(bus.dock), dockX(bus.dock))
            bus.travelled = 0f
            bus.speed = 0f
            towTruck.release()
        } else if (bus.dock >= 0 && towTruck.hasLeftDock) {
            docks[bus.dock] = null
            events += GameEvent.TowedOut(bus, bus.dock)
            bus.dock = -1
        }
    }

    private fun returnFromWaitingSlot(bus: Bus) {
        val dock = freeDock(bus) ?: return
        docks[dock] = bus
        bus.dock = dock
        bus.state = BusState.RETURNING
        bus.isComingBack = true
        bus.order = nextOrder++
        towTruck.backOut()
        events += GameEvent.Launched(bus)
    }

    // endregion

    private fun updateWalkers(dt: Float) {
        val it = walkers.iterator()
        while (it.hasNext()) {
            val w = it.next()
            w.time += dt
            if (w.progress < 1f) continue
            it.remove()
            val bus = w.bus
            bus.boarded++
            bus.bounce = 1f
            passengersLeft--
            events += GameEvent.Boarded(bus)
            if (bus.seatsLeft == 0) startLeaving(bus)
        }
    }

    private fun startLeaving(bus: Bus) {
        val path = leavingPath(bus.dock)
        bus.state = BusState.LEAVING
        bus.reversing = true
        bus.path = path
        bus.travelled = path.length
        bus.speed = 0f
        bus.crashTime = 0f
        bus.waited = 0f
        events += GameEvent.BusFilled(bus)
        val frozen = buses.filter { iceLeft(it) > 0 }
        filled++
        frozen.filter { iceLeft(it) == 0 }.forEach { events += GameEvent.Thawed(it) }
    }

    private fun checkEnd(dt: Float) {
        if (passengersLeft == 0 && buses.all { it.state == BusState.GONE }) {
            status = GameStatus.Won
            return
        }
        stuckTime = if (isStuck()) stuckTime + dt else 0f
        if (stuckTime >= stuckDelay) status = GameStatus.Lost(LoseReason.DOCKS_STUCK)
    }

    /**
     * Không xe nào ra bến được nữa (bến không đủ ô trống, hoặc mọi xe trong bãi đều bị chắn hay đóng băng),
     * băng chuyền không nhận thêm khách và không ai trên băng cùng màu với xe đang đậu.
     */
    fun isStuck(): Boolean {
        if (walkers.isNotEmpty() || unlocked.none { it }) return false
        if (docks.any { it != null && it.state != BusState.DOCKED }) return false
        if (ring.indices.any { ring[it] == null && canRefill(slotLane(it)) }) return false
        if (ring.any { pair -> pair != null && docks.any { it != null && it.color == pair.color && it.freeSeats > 0 } }) return false
        return buses.none { canLeaveLot(it) && hasRoomFor(it) }
    }

    /** Còn khách chờ để lấp chỗ trống ở làn [lane] của băng. */
    private fun canRefill(lane: Int) = queue(0, lane).isNotEmpty() || queue(1, lane).isNotEmpty()

    private fun canLeaveLot(bus: Bus) = when (bus.state) {
        BusState.PARKED -> iceLeft(bus) == 0 && !isBlocked(bus)
        BusState.CRASHING, BusState.TOWED, BusState.WAITING -> true
        else -> false
    }

    companion object {
        private const val MAX_STEP = 1f / 60f

        /** Số hàng đi qua cửa mỗi giây. */
        private const val RING_SPEED = 3.73f
        private const val ENTER_TIME = 0.3f
        private const val QUEUE_SPEED = 6f
        private const val DRIVE_SPEED = 42f
        private const val REVERSE_SPEED = 20f
        private const val ACCELERATION = 90f
        private const val CRASH_SPEED = 32f
        private const val CRASH_RETURN = 0.25f
        private const val FILLED_PAUSE = 0.35f
        private const val STUCK_DELAY = 1.5f
        private const val STUCK_WARNING = 0.5f
        private const val CHAIN_SHAKE = 0.6f
        private const val CLEAR_PAIR_DELAY = 0.02f
        private const val MAX_LOT_TRAVEL = 60f
        private const val HIT_STEP = 0.1f
        private const val REVERSE_ROOM = 9f
        private const val EXIT_X = 28f
        private const val LOOK_AHEAD = 1.8f
        private const val MAX_WAIT = 1.2f
    }
}
