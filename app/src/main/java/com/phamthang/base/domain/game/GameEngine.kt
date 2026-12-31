package com.phamthang.base.domain.game

import kotlin.math.abs
import kotlin.math.min

/**
 * Luật chơi, không phụ thuộc Android hay đồ họa.
 *
 * - Chạm vào xe: đường trước mặt trống thì xe chạy ra bến, vướng xe khác hoặc rào thì đâm và mất một tim.
 * - Xe đổi hướng quay 180° tại chỗ mỗi khi người chơi cho xe khác rời bãi.
 * - Hai xe nối xích chỉ đi cùng nhau: cần cả hai đường trống và hai ô bến trống.
 * - Xe đóng băng chưa chạy được; băng tan khi đã chở đầy đủ số xe.
 * - Vòng tròn quay theo chiều kim đồng hồ. Hàng khách đi ngang cửa ở đáy vòng sẽ lên xe cùng màu đang đậu.
 * - Chỗ trống trong vòng được khách từ hai đường chờ vào lấp.
 * - Ba skill trong [Skill]: đổi màu xe, lấp đầy xe đang đậu, kéo một xe ra ô chờ.
 * - Thắng: mọi xe đã rời đi và mọi khách đã được chở.
 * - Thua: đâm hết số tim của màn, hoặc không xe nào ra bến được nữa mà khách trong vòng cũng không lên được xe.
 */
class GameEngine(private val level: Level) {
    val buses: List<Bus> = level.buses.mapIndexed { i, s -> Bus(i, s) }

    private val partners = buses.map { bus -> buses.firstOrNull { it !== bus && it.spec.link != 0 && it.spec.link == bus.spec.link } }

    val ring = arrayOfNulls<RingRow>(Layout.RING_SLOTS)
    var ringRotation = 0f
        private set

    private val queues = arrayOf(ArrayDeque(level.leftQueue), ArrayDeque(level.rightQueue))

    /** Số hàng mà đường chờ còn phải dồn lên, giảm dần về 0. */
    private val queueLag = FloatArray(2)

    val walkers = ArrayList<Walker>()
    private val docks = arrayOfNulls<Bus>(Layout.DOCK_COUNT)
    private val unlocked = BooleanArray(Layout.DOCK_COUNT) { it < level.openDocks }

    var status: GameStatus = GameStatus.Playing
        private set
    var crashes = 0
        private set
    var passengersLeft = level.passengerRows.size * Layout.ROW_SIZE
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
        require(level.ring.size <= Layout.RING_SLOTS) { "Vòng tròn chỉ chứa ${Layout.RING_SLOTS} hàng" }
        level.ring.forEachIndexed { i, color -> ring[i] = RingRow(color, 0) }
    }

    fun isDockUnlocked(index: Int) = unlocked[index]

    /** Hàng chờ bên trái (0) hoặc bên phải (1). */
    fun queue(side: Int): List<BusColor> = queues[side]
    fun queueLag(side: Int) = queueLag[side]

    fun slotAngle(slot: Int) = Layout.DOOR_ANGLE - ringRotation + (slot + 0.5f) * SLOT_DEG

    /** Lấy các sự kiện mới và xóa khỏi hàng đợi. */
    fun drainEvents(consumer: (GameEvent) -> Unit) {
        for (i in events.indices) consumer(events[i])
        events.clear()
    }

    /** Xe đang chiếm bến: đang chạy vào, đang đậu hoặc chưa lùi ra xong. */
    fun busAt(index: Int): Bus? = docks[index]

    fun unlockDock(index: Int): Boolean {
        if (status != GameStatus.Playing || unlocked[index]) return false
        unlocked[index] = true
        events += GameEvent.DockUnlocked(index)
        return true
    }

    /** Khóa lại một bến trống. Trả về false khi bến có xe, đã khóa sẵn, hoặc ván đã kết thúc. */
    fun lockDock(index: Int): Boolean {
        if (status != GameStatus.Playing || !unlocked[index] || docks[index] != null) return false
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
        if (docks.indices.count(::isDockFree) < group.size) {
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
        val dock = docks.indices.firstOrNull(::isDockFree)
        if (dock == null) {
            bus.shake = 1f
            events += GameEvent.DocksFull(bus)
        }
        return dock
    }

    private fun isDockFree(index: Int) = unlocked[index] && docks[index] == null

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
            bus.parkAngle, Layout.BUS_WIDTH / 2, bus.size.length / 2 + MAX_LOT_TRAVEL / 2 + HIT_STEP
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
        corners += Vec(Layout.dockX(dock), Layout.DOCK_Z)
        return Path(corners)
    }

    /** Điểm trên làn đường, thẳng hàng với bến đậu nghiêng. */
    private fun dockEntryX(dock: Int): Float {
        val back = (Layout.LANE_Z - Layout.DOCK_Z) / forwardZ(Layout.DOCK_ANGLE)
        return Layout.dockX(dock) + forwardX(Layout.DOCK_ANGLE) * back
    }

    /** Đường rời bến: xe lùi về làn đường rồi chạy sang trái. Đường này được đi ngược khi lùi. */
    private fun leavingPath(dock: Int): Path {
        val entry = dockEntryX(dock)
        return Path(
            listOf(
                Vec(entry + REVERSE_ROOM, Layout.LANE_Z),
                Vec(entry, Layout.LANE_Z),
                Vec(Layout.dockX(dock), Layout.DOCK_Z)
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
        for (side in 0..1) queueLag[side] = (queueLag[side] - QUEUE_SPEED * dt).coerceAtLeast(0f)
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
        dockEntryX(bus.dock) + REVERSE_ROOM / 2, Layout.LANE_Z, 90f, Layout.BUS_WIDTH / 2, bus.size.length / 2 + 1f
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
            val angle = slotAngle(slot)
            val row = ring[slot]
            if (row != null) {
                row.entered = min(1f, row.entered + dt / ENTER_TIME)
                if (row.entered >= 1f && crosses(angle, turn, Layout.DOOR_ANGLE)) board(slot, row)
            } else {
                if (crosses(angle, turn, Layout.LEFT_ENTRY_ANGLE)) enter(slot, 0)
                else if (crosses(angle, turn, Layout.RIGHT_ENTRY_ANGLE)) enter(slot, 1)
            }
        }
        ringRotation = (ringRotation + turn) % 360f
    }

    /** Vòng quay làm góc giảm dần; đúng khi góc vừa đi qua [target] trong bước này. */
    private fun crosses(angle: Float, turn: Float, target: Float): Boolean {
        // Cộng trừ thay cho phép chia lấy dư: hàm này chạy hàng chục lần mỗi bước
        var ahead = angle - target
        while (ahead < 0f) ahead += 360f
        while (ahead >= 360f) ahead -= 360f
        return ahead < turn
    }

    private fun enter(slot: Int, side: Int) {
        val queue = queues[side]
        if (queue.isEmpty() || queueLag[side] > 0.35f) return
        ring[slot] = RingRow(queue.removeFirst(), if (side == 0) -1 else 1)
        queueLag[side] += 1f
    }

    private fun board(slot: Int, row: RingRow) {
        if (status != GameStatus.Playing) return
        val bus = buses.filter { it.state == BusState.DOCKED && it.color == row.color && it.freeSeats > 0 }
            .minByOrNull { it.order } ?: return
        ring[slot] = null
        send(bus) { seat -> Layout.ringPoint(Layout.DOOR_ANGLE, seat, tmp) }
    }

    /** Cho một hàng khách chạy ra xe. [placeSeat] đặt [tmp] vào chỗ đang đứng của từng người. */
    private inline fun send(bus: Bus, delay: Float = 0f, placeSeat: (Int) -> Unit) {
        bus.reserved += Layout.ROW_SIZE
        for (seat in 0 until Layout.ROW_SIZE) {
            placeSeat(seat)
            walkers += Walker(bus.color, bus, tmp.x, tmp.z, delay + (Layout.ROW_SIZE - 1 - seat) * 0.06f)
        }
    }

    // region Skill

    val towTruck = TowTruck()

    /** Lý do chưa dùng được [skill] lúc này, hoặc null khi dùng được. */
    fun skillError(skill: Skill): SkillError? = when {
        status != GameStatus.Playing -> SkillError.GAME_ENDED
        skill == Skill.REFRESH -> SkillError.NOTHING_TO_REFRESH.takeIf { refreshPlan().isEmpty }
        skill == Skill.TOW_TRUCK && towTruck.bus != null -> SkillError.WAITING_SLOT_BUSY
        else -> SkillError.NO_DOCKED_BUS.takeIf { busesWithSeats().isEmpty() }
    }

    /** Dùng [skill] ngay. Trả về lý do khi không dùng được, null khi đã có tác dụng. */
    fun useSkill(skill: Skill): SkillError? {
        skillError(skill)?.let { return it }
        when (skill) {
            Skill.REFRESH -> refresh()
            Skill.CLEAR -> clearDocks()
            Skill.TOW_TRUCK -> tow()
        }
        return null
    }

    private fun refresh() {
        val plan = refreshPlan()
        plan.colors.forEach { (bus, color) -> bus.color = color }
        for (swap in plan.swaps) {
            val row = ring[swap.slot] ?: continue
            ring[swap.slot] = RingRow(queues[swap.side][swap.row], row.side).also { it.entered = row.entered }
            queues[swap.side][swap.row] = row.color
        }
        events += GameEvent.Refreshed(plan.colors.keys.toList())
    }

    /** Xe đang đậu được phục vụ trước, rồi tới xe có đường trống. */
    private fun refreshPlan(): RefreshPlan {
        val targets = busesWithSeats() +
            buses.filter { it.isInLot }.sortedBy { if (iceLeft(it) == 0 && !isBlocked(it)) 0 else 1 }
        return RefreshPlan.create(targets, { it.state != BusState.CRASHING && it.reserved == 0 }, ring, queues.asList())
    }

    private fun busesWithSeats() = docks.filterNotNull().filter { it.state == BusState.DOCKED && it.freeSeats > 0 }

    /** Lấy khách cùng màu trong vòng tròn trước, rồi tới hai đường chờ, cho tới khi đầy mọi xe đang đậu. */
    private fun clearDocks() {
        var rows = 0
        for (bus in busesWithSeats()) {
            while (bus.freeSeats > 0) {
                val delay = rows++ * CLEAR_ROW_DELAY
                if (!sendFromRing(bus, delay) && !sendFromQueue(bus, delay)) break
            }
        }
    }

    private fun sendFromRing(bus: Bus, delay: Float): Boolean {
        val slot = ring.indexOfFirst { it?.color == bus.color }
        if (slot < 0) return false
        ring[slot] = null
        send(bus, delay) { seat -> Layout.ringPoint(slotAngle(slot), seat, tmp) }
        return true
    }

    private fun sendFromQueue(bus: Bus, delay: Float): Boolean {
        val side = queues.indices.filter { bus.color in queues[it] }.minByOrNull { queues[it].indexOf(bus.color) } ?: return false
        val row = queues[side].indexOf(bus.color)
        queues[side].removeAt(row)
        send(bus, delay) { seat -> Layout.queuePoint(if (side == 0) -1 else 1, row.toFloat(), seat, tmp) }
        return true
    }

    /** Kéo xe đang có ít khách cùng màu trong vòng nhất. */
    private fun tow() {
        val bus = busesWithSeats().minByOrNull { bus -> ring.count { it?.color == bus.color } } ?: return
        towTruck.start(bus, towTruck.pathToDock(bus, dockEntryX(bus.dock), bus.dock))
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
            bus.path = towTruck.pathToDock(bus, dockEntryX(bus.dock), bus.dock)
            bus.travelled = 0f
            bus.speed = 0f
            towTruck.release()
        } else if (bus.dock >= 0 && towTruck.hasLeftDock) {
            docks[bus.dock] = null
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
     * vòng tròn không nhận thêm khách và không ai trong vòng cùng màu với xe đang đậu.
     */
    fun isStuck(): Boolean {
        if (walkers.isNotEmpty() || unlocked.none { it }) return false
        if (docks.any { it != null && it.state != BusState.DOCKED }) return false
        if (ring.any { it == null } && queues.any { it.isNotEmpty() }) return false
        if (ring.any { row -> row != null && docks.any { it != null && it.color == row.color && it.freeSeats > 0 } }) return false
        val freeDocks = docks.indices.count(::isDockFree)
        return buses.none { canLeaveLot(it) && freeDocks >= if (partnerOf(it) == null) 1 else 2 }
    }

    private fun canLeaveLot(bus: Bus) = when (bus.state) {
        BusState.PARKED -> iceLeft(bus) == 0 && !isBlocked(bus)
        BusState.CRASHING, BusState.TOWED, BusState.WAITING -> true
        else -> false
    }

    companion object {
        const val SLOT_DEG = 360f / Layout.RING_SLOTS

        private const val MAX_STEP = 1f / 60f
        private const val RING_SPEED = 48f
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
        private const val CLEAR_ROW_DELAY = 0.04f
        private const val MAX_LOT_TRAVEL = 60f
        private const val HIT_STEP = 0.1f
        private const val REVERSE_ROOM = 9f
        private const val EXIT_X = 28f
        private const val LOOK_AHEAD = 1.8f
        private const val MAX_WAIT = 1.2f
    }
}
