package com.phamthang.base.ui.feature.game.scene

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Vec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Tiến trình ván chơi mà màn hình cần biết. [attempt] cho biết số liệu thuộc lượt chơi nào. */
data class SceneProgress(
    val attempt: Int,
    val crashes: Int,
    val passengersLeft: Int,
    val status: GameStatus
)

/** Sân chơi 3D. Chạy trên luồng OpenGL; [load] và [fast] gọi được từ luồng giao diện. */
class GameScene : ApplicationAdapter() {
    private val _progress = MutableStateFlow<SceneProgress?>(null)
    val progress: StateFlow<SceneProgress?> = _progress.asStateFlow()

    private val _crashes = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    /** Phát ra mỗi lần có xe đâm nhau, để màn hình rung máy. */
    val crashes: SharedFlow<Unit> = _crashes.asSharedFlow()

    private val _dockRequests = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    /** Phát ra số thứ tự ô bến bị khóa mà người chơi vừa chạm; ô chỉ mở khi gọi [unlockDock]. */
    val dockRequests: SharedFlow<Int> = _dockRequests.asSharedFlow()

    @Volatile
    var fast = false

    /** Dừng luật chơi khi có hộp thoại hoặc quảng cáo, để người chơi không bị xử thua trong lúc đó. */
    @Volatile
    var paused = false

    private class Request(val level: Level, val attempt: Int)

    @Volatile
    private var request: Request? = null
    private var attempt = 0

    internal var engine: GameEngine? = null
        private set

    private lateinit var shader: ToonShader
    private lateinit var ground: Batch
    private lateinit var openDocks: Batch
    private lateinit var lockedDocks: Batch
    private lateinit var people: Batch
    private lateinit var busBatches: Map<BusSize, Batch>
    private lateinit var particles: Batch
    private lateinit var labels: SeatLabels
    private lateinit var badges: DockBadges
    private val effects = Effects()

    // Camera dùng mã native của libGDX nên chỉ được tạo trong create()
    private lateinit var camera: PerspectiveCamera
    private val cameraHome = Vector3()
    private val corner = Vector3()
    private var pixelsPerUnit = 1f
    private var time = 0f
    private var cameraShake = 0f

    private val a = Vec()
    private val b = Vec()

    fun load(level: Level, attempt: Int) {
        request = Request(level, attempt)
    }

    fun unlockDock(index: Int) = Gdx.app.postRunnable { engine?.tapDock(index) }

    fun unlockAllDocks() = Gdx.app.postRunnable {
        for (i in 0 until Layout.DOCK_COUNT) engine?.tapDock(i)
    }

    override fun create() {
        camera = PerspectiveCamera(FIELD_OF_VIEW, 1f, 1f)
        shader = ToonShader()
        ground = Batch(Models.ground(), 1).apply { add(0f, 0f, 0f, 0f, 1f, 1f, 1f) }
        openDocks = Batch(Models.openDock(), Layout.DOCK_COUNT)
        lockedDocks = Batch(Models.lockedDock(), Layout.DOCK_COUNT)
        people = Batch(Models.person(), Batch.MAX_COPIES)
        busBatches = BusSize.entries.associateWith { Batch(Models.bus(it.length), 8) }
        particles = Batch(Models.particle(), Batch.MAX_COPIES)
        labels = SeatLabels()
        badges = DockBadges()
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                tap(screenX.toFloat(), screenY.toFloat())
                return true
            }
        }
    }

    /** Lùi camera vừa đủ để thấy trọn đường chờ, bến và bãi xe ở mọi tỉ lệ màn hình. */
    override fun resize(width: Int, height: Int) {
        if (width == 0 || height == 0) return
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        var near = 40f
        var far = 600f
        repeat(24) {
            val middle = (near + far) / 2
            placeCamera(middle)
            if (seesWholeBoard()) far = middle else near = middle
        }
        placeCamera(far)
        cameraHome.set(camera.position)
        val left = camera.project(corner.set(0f, 0f, Layout.DOCK_Z)).x
        pixelsPerUnit = camera.project(corner.set(1f, 0f, Layout.DOCK_Z)).x - left
        labels.resize(width, height)
        badges.resize(width, height)
    }

    private fun placeCamera(distance: Float) {
        val tilt = CAMERA_TILT * MathUtils.degreesToRadians
        camera.position.set(0f, distance * cos(tilt), CENTER_Z + distance * sin(tilt))
        camera.up.set(0f, 0f, -1f)
        camera.lookAt(0f, 0f, CENTER_Z)
        camera.near = distance * 0.5f
        camera.far = distance * 2f
        camera.update()
    }

    private fun seesWholeBoard(): Boolean = BOARD_CORNERS.all { (x, z) ->
        corner.set(x, 0f, z).prj(camera.combined)
        corner.x in -1f..1f && corner.y in -1f..1f
    }

    private fun tap(screenX: Float, screenY: Float) {
        val engine = engine ?: return
        if (paused) {
            // Hộp thoại và quảng cáo che hết sân chơi, nên chạm tới được đây nghĩa là chúng đã đóng
            paused = false
            return
        }
        val ray = camera.getPickRay(screenX, screenY)
        fun groundX(height: Float) = ray.origin.x + ray.direction.x * (height - ray.origin.y) / ray.direction.y
        fun groundZ(height: Float) = ray.origin.z + ray.direction.z * (height - ray.origin.y) / ray.direction.y

        val x = groundX(BUS_TAP_HEIGHT)
        val z = groundZ(BUS_TAP_HEIGHT)
        val bus = engine.buses
            .filter { it.state == BusState.PARKED && it.parkedBox().contains(x, z, BUS_TAP_MARGIN) }
            .minByOrNull { (it.x - x) * (it.x - x) + (it.z - z) * (it.z - z) }
        if (bus != null) {
            engine.tapBus(bus)
            return
        }
        val roadX = groundX(0f)
        if (groundZ(0f) in Layout.DOCK_Z - 4f..Layout.DOCK_Z + 4f) {
            for (i in 0 until Layout.DOCK_COUNT) {
                if (roadX in Layout.dockX(i) - Layout.DOCK_GAP / 2..Layout.dockX(i) + Layout.DOCK_GAP / 2) requestDock(engine, i)
            }
        }
    }

    private fun requestDock(engine: GameEngine, index: Int) {
        if (engine.status != GameStatus.Playing || engine.isDockUnlocked(index)) return
        paused = _dockRequests.tryEmit(index)
    }

    override fun render() {
        request?.let {
            request = null
            engine = GameEngine(it.level)
            attempt = it.attempt
            effects.clear()
            cameraShake = 0f
            paused = false
        }
        val dt = minOf(Gdx.graphics.deltaTime, 0.1f) * if (fast) 2f else 1f
        time += dt
        val engine = engine
        if (engine != null) {
            if (!paused) engine.update(dt)
            engine.drainEvents(::onEvent)
            _progress.value = SceneProgress(attempt, engine.crashes, engine.passengersLeft, engine.status)
        }
        effects.update(dt)
        cameraShake = (cameraShake - dt * 3f).coerceAtLeast(0f)
        draw(engine)
    }

    private fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Launched -> effects.smoke(event.bus.x, event.bus.z, 8)
            is GameEvent.Crashed -> {
                effects.crash((event.bus.x + event.other.x) / 2, (event.bus.z + event.other.z) / 2)
                cameraShake = 1f
                _crashes.tryEmit(Unit)
            }
            is GameEvent.BusFilled -> effects.confetti(event.bus.x, event.bus.z, 26)
            is GameEvent.DockUnlocked -> effects.confetti(Layout.dockX(event.index), Layout.DOCK_Z, 12)
            is GameEvent.DocksFull, is GameEvent.Boarded -> Unit
        }
    }

    private fun draw(engine: GameEngine?) {
        val gl = Gdx.gl
        gl.glClearColor(0.80f, 0.82f, 0.91f, 1f)
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT or GL20.GL_STENCIL_BUFFER_BIT)
        gl.glEnable(GL20.GL_DEPTH_TEST)
        gl.glDepthFunc(GL20.GL_LEQUAL)
        camera.position.set(cameraHome).add(sin(time * 70f) * cameraShake * 0.35f, 0f, cos(time * 83f) * cameraShake * 0.25f)
        camera.update()

        shader.begin(camera.combined)
        shader.drawGround(ground)
        if (engine == null) return
        collectDocks(engine)
        shader.drawGround(openDocks)
        shader.drawGround(lockedDocks)

        collectPeople(engine)
        collectBuses(engine)
        particles.clear()
        effects.addTo(particles)

        shader.beginShadows()
        shader.drawShadow(people)
        busBatches.values.forEach(shader::drawShadow)
        shader.endShadows()
        busBatches.values.forEach { shader.drawSolid(it, 0.07f) }
        shader.drawSolid(people, 0.075f)
        shader.drawSolid(particles)

        badges.begin()
        for (i in 0 until Layout.DOCK_COUNT) {
            if (!engine.isDockUnlocked(i)) badges.draw(camera, i, pixelsPerUnit)
        }
        badges.end()

        labels.begin()
        for (bus in engine.buses) {
            if (bus.state == BusState.DOCKED) {
                labels.draw(camera, bus, Layout.dockX(bus.dock) + 1.5f, Layout.DOCK_Z + LABEL_OFFSET, pixelsPerUnit)
            }
        }
        labels.end()
    }

    private fun collectDocks(engine: GameEngine) {
        openDocks.clear()
        lockedDocks.clear()
        for (i in 0 until Layout.DOCK_COUNT) {
            val batch = if (engine.isDockUnlocked(i)) openDocks else lockedDocks
            batch.add(Layout.dockX(i), 0f, Layout.DOCK_Z, Layout.DOCK_ANGLE * Layout.DEG, 1f, 1f, 1f)
        }
    }

    private fun collectBuses(engine: GameEngine) {
        busBatches.values.forEach(Batch::clear)
        for (bus in engine.buses) {
            if (bus.state == BusState.GONE) continue
            val roll = sin(bus.shake * 26f) * bus.shake * 0.14f
            busBatches[bus.size]?.add(
                bus.x, 0f, bus.z, bus.angle * Layout.DEG, bus.color.r, bus.color.g, bus.color.b,
                roll = roll, squash = 1f - bus.bounce * 0.05f
            )
        }
    }

    private fun collectPeople(engine: GameEngine) {
        people.clear()
        for (slot in engine.ring.indices) {
            val row = engine.ring[slot] ?: continue
            val angle = engine.slotAngle(slot)
            for (seat in 0 until Layout.ROW_SIZE) {
                Layout.ringPoint(angle, seat, a)
                if (row.entered < 1f) {
                    Layout.queuePoint(row.side, 0f, seat, b)
                    a.set(b.x + (a.x - b.x) * row.entered, b.z + (a.z - b.z) * row.entered)
                }
                addPerson(a.x, 0f, a.z, (180f - angle) * Layout.DEG, row.color, 0.55f)
            }
        }
        for (side in 0..1) collectQueue(engine, side)
        for (walker in engine.walkers) {
            val t = walker.progress
            val toX = walker.bus.x + sin(walker.bus.angle * Layout.DEG) * 1.5f
            val toZ = walker.bus.z - cos(walker.bus.angle * Layout.DEG) * 1.5f
            val yaw = atan2(toX - walker.fromX, -(toZ - walker.fromZ))
            val scale = 1f - 0.45f * t * t
            addPerson(
                walker.fromX + (toX - walker.fromX) * t, sin(t * PI.toFloat()) * 2.6f + t * 1.2f,
                walker.fromZ + (toZ - walker.fromZ) * t, yaw, walker.color, 0.9f, scale
            )
        }
    }

    private fun collectQueue(engine: GameEngine, side: Int) {
        val queue = engine.queue(side)
        val direction = if (side == 0) -1 else 1
        val lag = engine.queueLag(side)
        for (i in 0 until minOf(queue.size, VISIBLE_QUEUE_ROWS)) {
            Layout.queuePoint(direction, i + lag, 0, a)
            Layout.queuePoint(direction, i + lag, Layout.ROW_SIZE - 1, b)
            // Mặt hướng về phía vòng tròn, vuông góc với hàng ngang
            val yaw = atan2(-direction * (b.z - a.z), -(direction * (b.x - a.x)))
            for (seat in 0 until Layout.ROW_SIZE) {
                Layout.queuePoint(direction, i + lag, seat, a)
                addPerson(a.x, 0f, a.z, yaw, queue[i], if (lag > 0f) 0.55f else 0f)
            }
        }
    }

    private fun addPerson(x: Float, y: Float, z: Float, yaw: Float, color: BusColor, swing: Float, scale: Float = 1f) {
        val phase = time * 13f + x * 1.7f + z * 2.3f
        val hop = if (swing > 0f) abs(sin(phase)) * 0.1f else 0f
        people.add(x, y + hop, z, yaw, color.r, color.g, color.b, scale, phase = phase, swing = swing)
    }

    override fun dispose() {
        shader.dispose()
        labels.dispose()
        badges.dispose()
        listOf(ground, openDocks, lockedDocks, people, particles).forEach(Batch::dispose)
        busBatches.values.forEach(Batch::dispose)
    }

    private companion object {
        const val FIELD_OF_VIEW = 24f
        const val CAMERA_TILT = 24f
        const val CENTER_Z = -4f
        const val BUS_TAP_HEIGHT = 2f
        const val BUS_TAP_MARGIN = 0.5f
        const val LABEL_OFFSET = 5.4f

        /** Phần đường chờ nhìn thấy trên màn hình; khách phía sau không cần vẽ. */
        const val VISIBLE_QUEUE_ROWS = 22
        val BOARD_CORNERS = listOf(-16.6f to 34f, 16.6f to 34f, 0f to 36f, 0f to -41f)
    }
}
