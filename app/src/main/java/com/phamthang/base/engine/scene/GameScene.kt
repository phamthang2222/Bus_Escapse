package com.phamthang.base.engine.scene

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameEvent
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.belt.BeltShape
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Box
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.Vec
import com.phamthang.base.domain.game.geometry.forwardX
import com.phamthang.base.domain.game.geometry.forwardZ
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.domain.skin.MapSkin
import com.phamthang.base.engine.control.SkillController
import com.phamthang.base.engine.control.SlotController
import com.phamthang.base.engine.model.ClassicModels
import com.phamthang.base.engine.model.GroundModel
import com.phamthang.base.engine.model.IceModel
import com.phamthang.base.engine.model.Models
import com.phamthang.base.engine.model.PropSpot
import com.phamthang.base.engine.model.busArt
import com.phamthang.base.engine.model.busModel
import com.phamthang.base.engine.model.exhaust
import com.phamthang.base.engine.model.markFromTail
import com.phamthang.base.engine.model.roofHeight
import com.phamthang.base.engine.model.theme
import com.phamthang.base.engine.render.Batch
import com.phamthang.base.engine.render.ToonShader
import com.phamthang.base.engine.sound.GameSound
import com.phamthang.base.engine.sound.toSound
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tiến trình ván chơi mà màn hình cần biết. [attempt] cho biết số liệu thuộc lượt chơi nào. */
data class SceneProgress(
    val attempt: Int,
    val crashes: Int,
    val passengersLeft: Int,
    val status: GameStatus,
    val isAlmostLost: Boolean = false
)

/** Sân chơi 3D. Chạy trên luồng OpenGL; [load], [fast], [skin], [slots], [skills] và [intros] dùng được từ luồng giao diện. */
class GameScene(
    private val slots: SlotController = SlotController(),
    private val sounds: MutableSharedFlow<GameSound> = MutableSharedFlow(),
    private val skills: SkillController = SkillController()
) : ApplicationAdapter() {
    private val _progress = MutableStateFlow<SceneProgress?>(null)
    val progress: StateFlow<SceneProgress?> = _progress.asStateFlow()

    private val _crashes = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    /** Phát ra mỗi lần có xe đâm nhau, để màn hình rung máy. */
    val crashes: SharedFlow<Unit> = _crashes.asSharedFlow()

    @Volatile
    var fast = false

    /** Dáng xe đang dùng; đổi lúc nào cũng được, kể cả giữa ván. */
    @Volatile
    var skin = BusSkin.CLASSIC
    private var loadedSkin = BusSkin.CLASSIC

    /** Bối cảnh đang dùng; đổi lúc nào cũng được, kể cả giữa ván. */
    @Volatile
    var mapSkin = MapSkin.CLASSIC
    private var loadedMap = MapSkin.CLASSIC

    /** Còn skill để cứu ván không. Còn thì khi kẹt sẽ chờ lâu hơn trước khi thua. */
    @Volatile
    var hasSkillLeft = false

    /** Số điểm ảnh ở đáy màn hình bị thanh skill che; bãi xe được đẩy lên khỏi phần này. */
    @Volatile
    var bottomInset = 0
    private var loadedInset = 0

    /** Đang hướng dẫn thì [guideTarget] chỉ vào một xe đi được, cho tới khi xe đó được chạm. */
    @Volatile
    var isGuiding = false
    private val _guideTarget = MutableStateFlow<GuideTarget?>(null)
    val guideTarget: StateFlow<GuideTarget?> = _guideTarget.asStateFlow()
    private var guideBus: Bus? = null

    /** Câu giới thiệu khi người chơi gặp loại xe hoặc vật cản mới. */
    val intros = IntroGuide()

    /** Đang cho người chơi chọn xe để kéo thì [towChoices] có các xe đang đậu ở bến. */
    @Volatile
    var isChoosingTow = false
    private val _towChoices = MutableStateFlow<List<TowChoice>>(emptyList())
    val towChoices: StateFlow<List<TowChoice>> = _towChoices.asStateFlow()

    private class Request(val level: Level, val attempt: Int)

    @Volatile
    private var request: Request? = null
    private var attempt = 0

    internal var engine: GameEngine? = null
        private set

    private lateinit var shader: ToonShader
    private var backdrop: Backdrop? = null
    private lateinit var ground: Batch

    /** Vật trang trí của map hiện tại; map Classic không có. */
    private var props: List<Batch> = emptyList()
    private lateinit var openDocks: Batch
    private lateinit var lockedDocks: Batch
    private lateinit var truckDock: Batch
    private lateinit var waitingSlot: Batch
    private lateinit var towTruck: Batch
    private lateinit var flatLinks: Batch
    private lateinit var uprightLinks: Batch
    private lateinit var chainHooks: Batch
    private lateinit var people: Batch
    private lateinit var busBatches: Map<BusSize, Batch>
    private lateinit var particles: Batch
    private lateinit var iceBatches: Map<BusSize, IceBatches>
    private lateinit var keyFences: Batch
    private lateinit var countdownFences: Batch
    private lateinit var labels: SceneLabels
    private lateinit var badges: DockBadges
    private val effects = Effects()

    // Camera dùng mã native của libGDX nên chỉ được tạo trong create()
    private lateinit var camera: PerspectiveCamera
    private val cameraHome = Vector3()
    private val corner = Vector3()
    private var pixelsPerUnit = 1f
    private var rightEdge = 0f
    private var roadBottom = 0f
    private var time = 0f
    private var lastPuff = 0
    private var cameraShake = 0f

    private val a = Vec()
    private val b = Vec()

    fun load(level: Level, attempt: Int) {
        request = Request(level, attempt)
    }

    override fun create() {
        camera = PerspectiveCamera(FIELD_OF_VIEW, 1f, 1f)
        shader = ToonShader()
        buildMap(mapSkin)
        waitingSlot = Batch(Models.waitingSlot(), 1)
        towTruck = Batch(Models.towTruck(), 1)
        flatLinks = Batch(Models.chainLink(isFlat = true), 16)
        uprightLinks = Batch(Models.chainLink(isFlat = false), 16)
        chainHooks = Batch(Models.chainHook(), 8)
        people = Batch(Models.person(), Batch.MAX_COPIES)
        busBatches = buildBuses(skin)
        particles = Batch(Models.particle(), Batch.MAX_COPIES)
        iceBatches = buildIce(skin)
        keyFences = Batch(Models.fence("F2473C", "FFFFFF"), 8)
        countdownFences = Batch(Models.fence("FFC414", "33364A"), 8)
        labels = SceneLabels()
        badges = DockBadges()
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                tap(screenX.toFloat(), screenY.toFloat())
                return true
            }
        }
    }

    private fun buildBuses(skin: BusSkin): Map<BusSize, Batch> {
        loadedSkin = skin
        return BusSize.entries.associateWith { size ->
            val model = busModel(skin, size)
            Batch(model, model.copiesUpTo(MAX_BUS_COPIES), busArt(skin, size))
        }
    }

    /** Băng phải cao hơn nóc xe nên dựng lại theo skin. */
    private fun buildIce(skin: BusSkin) = BusSize.entries.associateWith { size ->
        val model = IceModel(size, roofHeight(skin, size))
        IceBatches(Batch(model.glass(), MAX_ICE_COPIES), Batch(model.streaks(), MAX_ICE_COPIES), Batch(model.frame(), MAX_ICE_COPIES))
    }

    /** Ba phần của khối băng, xem [IceModel]. */
    private class IceBatches(val glass: Batch, val streaks: Batch, val frame: Batch) {
        val all = listOf(glass, streaks, frame)
    }

    private fun buildMap(map: MapSkin) {
        loadedMap = map
        val theme = map.theme
        backdrop = theme.backdrop?.let { Backdrop(it, theme.split) }
        buildGround(engine)
        openDocks = Batch(Models.openDock(theme), Layout.DOCK_COUNT)
        lockedDocks = Batch(Models.lockedDock(theme), Layout.DOCK_COUNT)
        truckDock = Batch(ClassicModels.truckDock(theme), 1)
    }

    private fun disposeMap() {
        backdrop?.dispose()
        disposeGround()
        listOf(openDocks, lockedDocks, truckDock).forEach(Batch::dispose)
    }

    /** Dựng mặt đất và vật trang trí, hai thứ đổi theo cả map lẫn hình băng chuyền của màn chơi. */
    private fun buildGround(engine: GameEngine?) {
        val belt = engine?.belt ?: Belt(BeltShape.CIRCLE, EMPTY_BELT_ROWS)
        val hasTruck = engine?.isTruckDock(Layout.TRUCK_DOCK) == true
        val theme = loadedMap.theme
        ground = Batch(GroundModel(belt, hasTruck, theme).build(), 1).apply { add(0f, 0f, 0f, 0f, 1f, 1f, 1f) }
        props = listOf(theme.leftProp, theme.rightProp).mapIndexedNotNull { side, model ->
            if (model == null) return@mapIndexedNotNull null
            val spot = PropSpot.find(belt, hasTruck, side)
            Batch(model(), 1).apply { add(spot.x, 0f, spot.z, 0f, 1f, 1f, 1f, scale = spot.scale) }
        }
    }

    private fun disposeGround() {
        ground.dispose()
        props.forEach(Batch::dispose)
    }

    /** Lùi camera vừa đủ để thấy trọn đường chờ, bến và bãi xe ở mọi tỉ lệ màn hình. */
    override fun resize(width: Int, height: Int) {
        if (width == 0 || height == 0) return
        loadedInset = bottomInset
        val covered = 2f * loadedInset / height
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        var near = 40f
        var far = 600f
        repeat(24) {
            val middle = (near + far) / 2
            placeCamera(middle, covered)
            if (seesWholeBoard(covered)) far = middle else near = middle
        }
        placeCamera(far, covered)
        cameraHome.set(camera.position)
        val left = camera.project(corner.set(0f, 0f, Layout.DOCK_Z)).x
        rightEdge = findRightEdge(width.toFloat())
        roadBottom = camera.project(corner.set(0f, 0f, Layout.ROAD_BOTTOM)).y
        pixelsPerUnit = camera.project(corner.set(1f, 0f, Layout.DOCK_Z)).x - left
        labels.resize(width, height)
        badges.resize(width, height)
        guideBus?.let { if (_guideTarget.value != null) _guideTarget.value = guideTo(it) }
    }

    /** Mép phải màn hình ở hàng ô bến, tính ở lưng chừng thân xe. */
    private fun findRightEdge(width: Float): Float {
        val left = camera.project(corner.set(0f, BUS_TAP_HEIGHT, Layout.DOCK_Z)).x
        val unit = camera.project(corner.set(1f, BUS_TAP_HEIGHT, Layout.DOCK_Z)).x - left
        return (width - left) / unit
    }

    /** [covered] là phần đáy màn hình bị che, trên thang -1..1 của màn hình. */
    private fun placeCamera(distance: Float, covered: Float) {
        val tilt = CAMERA_TILT * MathUtils.degreesToRadians
        val center = CENTER_Z + distance * tan(FIELD_OF_VIEW / 2 * MathUtils.degreesToRadians) * covered / 2
        camera.position.set(0f, distance * cos(tilt), center + distance * sin(tilt))
        camera.up.set(0f, 0f, -1f)
        camera.lookAt(0f, 0f, center)
        camera.near = distance * 0.5f
        camera.far = distance * 2f
        camera.update()
    }

    private fun seesWholeBoard(covered: Float): Boolean = BOARD_CORNERS.all { (x, z) ->
        corner.set(x, 0f, z).prj(camera.combined)
        corner.x in -1f..1f && corner.y in -1f + covered..1f
    }

    private fun updateGuide(engine: GameEngine) {
        if (!isGuiding) {
            guideBus = null
            _guideTarget.value = null
            return
        }
        val bus = guideBus ?: engine.suggestedBus()?.also {
            guideBus = it
            _guideTarget.value = guideTo(it)
        }
        if (bus?.state != BusState.PARKED) _guideTarget.value = null
    }

    private fun guideTo(bus: Bus) = GuideTarget(bus.color, outlineOf(bus, bus.parkedBox(margin = GUIDE_MARGIN)))

    /** Hình bao của [bus] trên màn hình, lấy từ tám góc của khối hộp có đáy là [box]. */
    private fun outlineOf(bus: Bus, box: Box): List<ScreenPoint> {
        val height = Gdx.graphics.height
        return convexHull(box.corners().flatMap { point ->
            listOf(0f, roofHeight(loadedSkin, bus.size)).map { y ->
                camera.project(corner.set(point.x, y, point.z)).let { ScreenPoint(it.x, height - it.y) }
            }
        })
    }

    /** Giữa mép trên của [bus] trên màn hình. */
    private fun topOf(bus: Bus): ScreenPoint {
        val outline = outlineOf(bus, bus.parkedBox())
        return ScreenPoint((outline.minOf { it.x } + outline.maxOf { it.x }) / 2, outline.minOf { it.y })
    }

    /** Game đang dừng nên xe đứng yên; [StateFlow] tự bỏ qua khi danh sách không đổi. */
    private fun updateTowChoices(engine: GameEngine) {
        _towChoices.value = if (!isChoosingTow) emptyList()
        else engine.busesWithSeats().map { TowChoice(it.id, engine.canTow(it), outlineOf(it, it.box())) }
    }

    private fun tap(screenX: Float, screenY: Float) {
        val engine = engine ?: return
        if (slots.isPaused) {
            // Hộp thoại và quảng cáo che hết sân chơi, nên chạm tới được đây nghĩa là chúng đã đóng
            slots.resumeGame()
            return
        }
        val guided = guideBus
        if (guided != null && _guideTarget.value != null) {
            // Lớp hướng dẫn chỉ cho chạm lọt qua chỗ chiếc xe đang được chỉ
            engine.tapBus(guided)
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
            intros.onBusTapped()
            return
        }
        val roadX = groundX(0f)
        val roadZ = groundZ(0f)
        val towed = engine.towTruck.bus
        if (towed != null && abs(roadZ - Layout.DOCK_Z) <= DOCK_TAP_HALF_LENGTH && roadX > engine.towTruck.noseX - WAITING_TAP_MARGIN) {
            engine.tapBus(towed)
            intros.onBusTapped()
            return
        }
        if (engine.status != GameStatus.Playing) return
        (0 until engine.dockCount).firstOrNull { isDockAt(engine, it, roadX, roadZ) }?.let(slots::click)
    }

    private fun isDockAt(engine: GameEngine, dock: Int, x: Float, z: Float): Boolean {
        val isTruckDock = engine.isTruckDock(dock)
        val halfWidth = if (isTruckDock) Layout.TRUCK_DOCK_WIDTH / 2 else Layout.DOCK_GAP / 2
        val halfLength = if (isTruckDock) Layout.TRUCK_DOCK_LENGTH / 2 else DOCK_TAP_HALF_LENGTH
        return abs(x - engine.dockX(dock)) <= halfWidth && abs(z - engine.dockZ(dock)) <= halfLength
    }

    override fun render() {
        request?.let {
            request = null
            val loaded = GameEngine(it.level).also(slots::onLevelLoaded)
            engine = loaded
            disposeGround()
            buildGround(loaded)
            skills.onLevelLoaded()
            attempt = it.attempt
            effects.clear()
            cameraShake = 0f
            guideBus = null
        }
        if (bottomInset != loadedInset) resize(Gdx.graphics.width, Gdx.graphics.height)
        val wantedSkin = skin
        if (wantedSkin != loadedSkin) {
            busBatches.values.forEach(Batch::dispose)
            busBatches = buildBuses(wantedSkin)
            iceBatches.values.flatMap { it.all }.forEach(Batch::dispose)
            iceBatches = buildIce(wantedSkin)
        }
        val wantedMap = mapSkin
        if (wantedMap != loadedMap) {
            disposeMap()
            buildMap(wantedMap)
        }
        val dt = minOf(Gdx.graphics.deltaTime, 0.1f) * if (fast) 2f else 1f
        time += dt
        val engine = engine
        if (engine != null) {
            slots.runCommands(engine)
            skills.runCommands(engine)
            engine.towTruck.rightEdge = rightEdge
            // Tính theo giờ thật, không theo tốc độ x2
            engine.stuckDelay = (if (hasSkillLeft) STUCK_DELAY_WITH_SKILL else STUCK_DELAY) * if (fast) 2f else 1f
            val before = engine.status
            if (!slots.isPaused) engine.update(dt)
            engine.drainEvents { onEvent(engine, it) }
            if (before == GameStatus.Playing) playResult(engine.status)
            updateGuide(engine)
            updateTowChoices(engine)
            intros.update(engine, dt, isAllowed = !isGuiding && !isChoosingTow) { topOf(it) }
            _progress.value = SceneProgress(
                attempt, engine.crashes, engine.passengersLeft, engine.status, engine.isAlmostLost
            )
        }
        effects.update(dt)
        cameraShake = (cameraShake - dt * 3f).coerceAtLeast(0f)
        draw(engine)
    }

    private fun playResult(status: GameStatus) {
        when (status) {
            GameStatus.Playing -> Unit
            GameStatus.Won -> sounds.tryEmit(GameSound.WIN)
            is GameStatus.Lost -> sounds.tryEmit(GameSound.LOSE)
        }
    }

    private fun onEvent(engine: GameEngine, event: GameEvent) {
        slots.onGameEvent(event)
        skills.onGameEvent(event)
        event.toSound(loadedSkin)?.let(sounds::tryEmit)
        when (event) {
            is GameEvent.Launched -> {
                effects.smoke(event.bus.x, event.bus.z, 8)
                // Xích bung ra ngay lúc cặp xe xuất phát
                if (event.bus.spec.link != 0) effects.confetti(event.bus.x, event.bus.z, 6)
            }
            is GameEvent.TowedBusReturned -> effects.smoke(event.bus.x, event.bus.z, 6)
            is GameEvent.Refreshed -> event.buses.forEach { effects.confetti(it.x, it.z, 5) }
            is GameEvent.Crashed -> {
                val other = event.other
                if (other != null) effects.crash((event.bus.x + other.x) / 2, (event.bus.z + other.z) / 2)
                else effects.crash(event.bus.x, event.bus.z)
                cameraShake = 1f
                _crashes.tryEmit(Unit)
            }
            is GameEvent.BusFilled -> effects.confetti(event.bus.x, event.bus.z, 26)
            is GameEvent.DockUnlocked -> effects.confetti(engine.dockX(event.index), engine.dockZ(event.index), 12)
            is GameEvent.TowedOut -> effects.confetti(engine.dockX(event.dock), engine.dockZ(event.dock), 26)
            is GameEvent.DockLocked -> effects.smoke(engine.dockX(event.index), engine.dockZ(event.index), 8)
            is GameEvent.FenceOpened -> {
                effects.smoke(event.fence.x, event.fence.z, 10)
                effects.confetti(event.fence.x, event.fence.z, 14)
            }
            is GameEvent.Thawed -> {
                effects.smoke(event.bus.x, event.bus.z, 6)
                effects.iceShards(event.bus.x, event.bus.z)
            }
            is GameEvent.Towed, is GameEvent.DocksFull, is GameEvent.StillFrozen, is GameEvent.Boarded -> Unit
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

        backdrop?.draw(Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat(), roadBottom)
        shader.begin(camera.combined)
        shader.drawGround(ground)
        if (engine == null) return
        collectDocks(engine)
        collectTowing(engine)
        shader.drawGround(openDocks)
        shader.drawGround(lockedDocks)
        shader.drawGround(truckDock)
        shader.drawGround(waitingSlot)

        collectPeople(engine)
        collectBuses(engine)
        collectFences(engine)
        collectChains(engine)
        particles.clear()
        effects.addTo(particles)

        shader.beginShadows()
        shader.drawShadow(people)
        props.forEach(shader::drawShadow)
        busBatches.values.forEach(shader::drawShadow)
        shader.drawShadow(towTruck)
        shader.drawShadow(keyFences)
        shader.drawShadow(countdownFences)
        shader.endShadows()
        busBatches.values.forEach { shader.drawSolid(it, 0.07f) }
        iceBatches.values.forEach { shader.drawSolid(it.frame) }
        shader.drawSolid(towTruck, 0.07f)
        shader.drawSolid(chainHooks, 0.05f)
        shader.drawSolid(uprightLinks, 0.06f)
        shader.drawSolid(flatLinks, 0.06f)
        shader.drawSolid(keyFences, 0.07f)
        shader.drawSolid(countdownFences, 0.07f)
        shader.drawSolid(people, 0.075f)
        props.forEach { shader.drawSolid(it, 0.06f) }
        shader.drawSolid(particles)
        for (ice in iceBatches.values) {
            shader.drawGlass(ice.glass, ICE_ALPHA)
            shader.drawGlass(ice.streaks, ICE_STREAK_ALPHA)
        }

        badges.begin()
        for (i in 0 until engine.dockCount) {
            if (!engine.isDockUnlocked(i) && slots.isShowIconAds(i)) badges.draw(camera, engine.dockX(i), pixelsPerUnit)
        }
        badges.end()

        labels.begin()
        for (bus in engine.buses) {
            if (bus.state == BusState.WAITING) {
                labels.drawSeats(camera, bus, rightEdge - WAITING_LABEL_INSET, Layout.DOCK_Z - WAITING_LABEL_OFFSET, pixelsPerUnit)
            }
            if (bus.state == BusState.DOCKED) {
                val offset = if (bus.size == BusSize.TRUCK) TRUCK_LABEL_OFFSET else LABEL_OFFSET
                labels.drawSeats(camera, bus, engine.dockX(bus.dock) + 1.5f, engine.dockZ(bus.dock) + offset, pixelsPerUnit)
            }
        }
        drawTruckCapacity(engine)
        drawMarks(engine)
        labels.end()
    }

    /** Số ghế ghi ở nửa dưới của ô lớn khi ô còn trống. */
    private fun drawTruckCapacity(engine: GameEngine) {
        val dock = Layout.TRUCK_DOCK
        if (!engine.isTruckDock(dock) || engine.busAt(dock) != null) return
        labels.drawCapacity(
            camera, engine.dockX(dock) - forwardX(Layout.DOCK_ANGLE) * CAPACITY_BACK,
            engine.dockZ(dock) - forwardZ(Layout.DOCK_ANGLE) * CAPACITY_BACK, pixelsPerUnit, BusSize.TRUCK.seats
        )
    }

    /** Cỡ của các dấu thuộc [intro]: phập phồng khi đang được giới thiệu. */
    private fun pulse(intro: Intro) =
        if (intros.target.value?.intro == intro) 1.15f + 0.15f * sin(time * PULSE_SPEED) else 1f

    /** Dấu hỏi, chìa khóa, dấu xoay và số đếm ngược, đặt ở đuôi xe để không che mũi tên. */
    private fun drawMarks(engine: GameEngine) {
        val introBus = intros.target.value?.takeIf { it.intro == Intro.FROZEN }?.busId
        val hiddenUnit = pixelsPerUnit * pulse(Intro.HIDDEN_COLOR)
        val spinUnit = pixelsPerUnit * pulse(Intro.SPINNER)
        val keyUnit = pixelsPerUnit * pulse(Intro.KEY)
        val countdownUnit = pixelsPerUnit * pulse(Intro.COUNTDOWN_FENCE)
        for (bus in engine.buses) {
            if (bus.state != BusState.PARKED && bus.state != BusState.CRASHING) continue
            val back = bus.size.length / 2 - markFromTail(loadedSkin, bus.size)
            val x = bus.x - sin(bus.angle * Layout.DEG) * back
            val z = bus.z + cos(bus.angle * Layout.DEG) * back
            val roof = roofHeight(loadedSkin, bus.size)
            val ice = engine.iceLeft(bus)
            when {
                // Nhãn giới thiệu trên xe đã ghi con số này
                ice > 0 -> if (introBus != bus.id) labels.drawCountdown(camera, x, roof, z, pixelsPerUnit, ice, isIce = true)
                bus.spec.isSpinner -> labels.drawSpin(camera, x, roof + bus.lift, z, spinUnit)
                bus.spec.hasKey -> labels.drawKey(camera, x, roof, z, keyUnit)
                engine.isColorHidden(bus) -> labels.drawQuestion(camera, x, roof, z, hiddenUnit)
            }
        }
        for (fence in engine.fences) {
            if (engine.isOpen(fence)) continue
            if (fence.openAfter == 0) labels.drawKey(camera, fence.x, FENCE_HEIGHT, fence.z, keyUnit)
            else labels.drawCountdown(
                camera, fence.x, FENCE_HEIGHT, fence.z, countdownUnit, engine.countdown(fence), isIce = false
            )
        }
    }

    private fun collectFences(engine: GameEngine) {
        keyFences.clear()
        countdownFences.clear()
        for (fence in engine.fences) {
            if (engine.isOpen(fence)) continue
            val batch = if (fence.openAfter == 0) keyFences else countdownFences
            batch.add(fence.x, 0f, fence.z, fence.angle * Layout.DEG, 1f, 1f, 1f)
        }
    }

    private fun collectChains(engine: GameEngine) {
        flatLinks.clear()
        uprightLinks.clear()
        chainHooks.clear()
        val scale = pulse(Intro.LINKED)
        for (bus in engine.buses) {
            val partner = engine.partnerOf(bus) ?: continue
            if (!bus.isInLot || partner.id < bus.id) continue
            chainHookOf(bus, a)
            chainHookOf(partner, b)
            chainHooks.add(a.x, CHAIN_HEIGHT, a.z, 0f, 1f, 1f, 1f, scale = scale)
            chainHooks.add(b.x, CHAIN_HEIGHT, b.z, 0f, 1f, 1f, 1f, scale = scale)
            val dx = b.x - a.x
            val dz = b.z - a.z
            // Số mắt lẻ để hai đầu dây đều là mắt nằm ngang
            val count = (sqrt(dx * dx + dz * dz) / CHAIN_LINK_LENGTH).toInt() or 1
            for (i in 0 until count) {
                val t = (i + 0.5f) / count
                val y = CHAIN_HEIGHT + CHAIN_ABOVE_HOOK - sin(t * PI.toFloat()) * CHAIN_SAG
                val batch = if (i % 2 == 0) flatLinks else uprightLinks
                batch.add(a.x + dx * t, y, a.z + dz * t, atan2(dx, -dz), 1f, 1f, 1f, scale = scale)
            }
        }
    }

    /** Khoen xích nằm ở đuôi xe để không che mũi tên. */
    private fun chainHookOf(bus: Bus, out: Vec) {
        val back = bus.size.length / 2 - minOf(HOOK_FROM_TAIL, markFromTail(loadedSkin, bus.size) + HOOK_AHEAD_OF_MARK)
        out.set(bus.x - sin(bus.angle * Layout.DEG) * back, bus.z + cos(bus.angle * Layout.DEG) * back)
    }

    private fun collectDocks(engine: GameEngine) {
        openDocks.clear()
        lockedDocks.clear()
        truckDock.clear()
        for (i in 0 until engine.dockCount) {
            val batch = if (engine.isTruckDock(i)) truckDock else if (engine.isDockUnlocked(i)) openDocks else lockedDocks
            batch.add(engine.dockX(i), 0f, engine.dockZ(i), Layout.DOCK_ANGLE * Layout.DEG, 1f, 1f, 1f)
        }
    }

    /** Ô chờ chỉ hiện khi có xe đang nằm hoặc đang được kéo tới. */
    private fun collectTowing(engine: GameEngine) {
        waitingSlot.clear()
        towTruck.clear()
        val truck = engine.towTruck
        if (truck.bus == null) return
        val center = truck.noseX - WAITING_SLOT_GAP + Models.WAITING_SLOT_HALF
        waitingSlot.add(center, 0f, Layout.DOCK_Z, -90f * Layout.DEG, 1f, 1f, 1f)
        if (truck.isVisible) towTruck.add(truck.x, 0f, truck.z, truck.angle * Layout.DEG, 1f, 1f, 1f)
    }

    private fun collectBuses(engine: GameEngine) {
        busBatches.values.forEach(Batch::clear)
        iceBatches.values.flatMap { it.all }.forEach(Batch::clear)
        val puff = (time * PUFFS_PER_SECOND).toInt()
        val isPuffing = puff != lastPuff
        lastPuff = puff
        for (bus in engine.buses) {
            if (bus.state == BusState.GONE) continue
            // Truck đi được ngay thì nổ máy chờ: rung, phồng nhẹ theo nhịp và nhả khói để mời bấm
            val isInviting = bus.size == BusSize.TRUCK && bus.state == BusState.PARKED && !engine.isBlocked(bus)
            if (isInviting && isPuffing) puffExhaust(bus)
            val roll = sin(bus.shake * 26f) * bus.shake * 0.14f + if (isInviting) sin(time * 38f) * 0.006f else 0f
            val isHidden = engine.isColorHidden(bus)
            busBatches[bus.size]?.add(
                bus.x, bus.lift, bus.z, bus.angle * Layout.DEG,
                if (isHidden) HIDDEN_R else bus.color.r,
                if (isHidden) HIDDEN_G else bus.color.g,
                if (isHidden) HIDDEN_B else bus.color.b,
                roll = roll, squash = 1f - bus.bounce * 0.05f,
                scale = if (isInviting) 1.02f + 0.03f * sin(time * 4.5f) else 1f
            )
            if (engine.iceLeft(bus) > 0) {
                iceBatches[bus.size]?.all?.forEach {
                    it.add(bus.x, 0f, bus.z, bus.angle * Layout.DEG, 1f, 1f, 1f, roll = roll)
                }
            }
        }
    }

    /** Khói bay sang hai bên và về phía đuôi từ hai ống xả của Truck. */
    private fun puffExhaust(bus: Bus) {
        val pipe = exhaust(loadedSkin)
        val c = cos(bus.angle * Layout.DEG)
        val s = sin(bus.angle * Layout.DEG)
        for (side in intArrayOf(-1, 1)) {
            val across = side * pipe.across
            effects.exhaust(
                bus.x + across * c + pipe.forward * s, pipe.height,
                bus.z + across * s - pipe.forward * c,
                side * 2.4f * c - 1.6f * s, side * 2.4f * s + 1.6f * c
            )
        }
    }

    private fun collectPeople(engine: GameEngine) {
        people.clear()
        for (slot in engine.ring.indices) {
            val pair = engine.ring[slot] ?: continue
            val lane = engine.slotLane(slot)
            for (seat in 0 until Layout.PAIR_SIZE) {
                val yaw = engine.belt.place(engine.slotRow(slot), lane, seat, a)
                val side = pair.side
                if (side != null && pair.entered < 1f) {
                    engine.belt.placeInQueue(side, 0f, lane, seat, b)
                    a.set(b.x + (a.x - b.x) * pair.entered, b.z + (a.z - b.z) * pair.entered)
                }
                addPerson(a.x, 0f, a.z, yaw, pair.color, 0.55f)
            }
        }
        for (side in 0..1) for (lane in 0 until Layout.PAIRS_PER_ROW) collectQueue(engine, side, lane)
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

    private fun collectQueue(engine: GameEngine, side: Int, lane: Int) {
        val queue = engine.queue(side, lane)
        val lag = engine.queueLag(side, lane)
        for (i in 0 until minOf(queue.size, VISIBLE_QUEUE_ROWS)) for (seat in 0 until Layout.PAIR_SIZE) {
            val yaw = engine.belt.placeInQueue(side, i + lag, lane, seat, a)
            addPerson(a.x, 0f, a.z, yaw, queue[i], if (lag > 0f) 0.55f else 0f)
        }
    }

    private fun addPerson(x: Float, y: Float, z: Float, yaw: Float, color: BusColor, swing: Float, scale: Float = 1f) {
        val phase = time * 13f + x * 1.7f + z * 2.3f
        val hop = if (swing > 0f) abs(sin(phase)) * 0.1f else 0f
        people.add(x, y + hop, z, yaw, color.r, color.g, color.b, scale * PERSON_SCALE, phase = phase, swing = swing)
    }

    override fun dispose() {
        shader.dispose()
        labels.dispose()
        badges.dispose()
        disposeMap()
        listOf(
            waitingSlot, towTruck, people, particles, keyFences, countdownFences,
            flatLinks, uprightLinks, chainHooks
        ).forEach(Batch::dispose)
        busBatches.values.forEach(Batch::dispose)
        iceBatches.values.flatMap { it.all }.forEach(Batch::dispose)
    }

    private companion object {
        const val FIELD_OF_VIEW = 24f
        const val CAMERA_TILT = 24f
        const val CENTER_Z = -4f
        const val BUS_TAP_HEIGHT = 2f
        const val BUS_TAP_MARGIN = 0.5f
        const val DOCK_TAP_HALF_LENGTH = 4f
        const val GUIDE_MARGIN = 0f
        const val LABEL_OFFSET = 5.4f
        const val TRUCK_LABEL_OFFSET = 8.2f
        const val FENCE_HEIGHT = 1.9f
        const val HOOK_FROM_TAIL = 0.75f
        const val HOOK_AHEAD_OF_MARK = 0.3f
        const val CHAIN_HEIGHT = 3.4f
        const val CHAIN_ABOVE_HOOK = 0.22f
        const val CHAIN_SAG = 0.25f
        const val CHAIN_LINK_LENGTH = 1f
        const val WAITING_TAP_MARGIN = 1f
        const val WAITING_SLOT_GAP = 0.4f
        const val WAITING_LABEL_INSET = 1.9f
        const val WAITING_LABEL_OFFSET = 3.9f

        /** Số giây kẹt trước khi thua; còn skill thì chờ lâu hơn cho kịp bấm. */
        const val STUCK_DELAY = 1.5f
        const val STUCK_DELAY_WITH_SKILL = 6f

        /** Màu xám của xe giấu màu. */
        const val HIDDEN_R = 0.62f
        const val HIDDEN_G = 0.64f
        const val HIDDEN_B = 0.72f

        const val MAX_BUS_COPIES = 8
        const val MAX_ICE_COPIES = 4
        const val ICE_ALPHA = 0.38f
        const val ICE_STREAK_ALPHA = 0.45f
        const val CAPACITY_BACK = 3.9f
        const val PULSE_SPEED = 6f
        const val PUFFS_PER_SECOND = 6f
        const val PERSON_SCALE = 1.17f

        /** Băng chuyền trống vẽ tạm trước khi vào màn. */
        const val EMPTY_BELT_ROWS = 18

        /** Phần đường chờ nhìn thấy trên màn hình; khách phía sau không cần vẽ. */
        const val VISIBLE_QUEUE_ROWS = 18
        val BOARD_CORNERS = listOf(-16.6f to 34f, 16.6f to 34f, 0f to 36f, 0f to -43.8f)
    }
}
