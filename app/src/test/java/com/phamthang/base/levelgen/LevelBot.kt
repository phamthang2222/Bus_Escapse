package com.phamthang.base.levelgen

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.bus.BusState
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.level.Level
import kotlin.random.Random

/** Người chơi máy, không bao giờ đâm xe và không mở thêm ô bến. */
enum class LevelBot {
    /** Chạm đại một xe không bị chắn, không nhìn màu khách. */
    CARELESS,

    /** Ưu tiên màu đang có nhiều khách trên băng chuyền và chờ khi chưa có màu hợp. */
    CAREFUL;

    /** Tỉ lệ thắng, từ 0 tới 1. */
    fun winRate(level: Level, games: Int): Float = (1..games).count { wins(level, Random(it)) } / games.toFloat()

    fun wins(level: Level, random: Random): Boolean {
        val engine = GameEngine(level)
        var time = 0f
        while (engine.status == GameStatus.Playing && time < TIME_LIMIT) {
            repeat(15) { engine.update(1f / 30f) }
            time += 0.5f
            choose(engine, random)?.let(engine::tapBus)
        }
        return engine.status == GameStatus.Won && engine.crashes == 0
    }

    private fun choose(engine: GameEngine, random: Random): Bus? {
        val docked = engine.buses.filter { it.state == BusState.ARRIVING || it.state == BusState.DOCKED }
        val ready = engine.buses.filter {
            it.state == BusState.PARKED && engine.iceLeft(it) == 0 && !engine.isBlocked(it) && engine.hasRoomFor(it)
        }
        if (this == CARELESS) return if (random.nextBoolean()) ready.randomOrNull(random) else null

        fun waiting(bus: Bus) = engine.ring.count { it?.color == bus.color } * Layout.PAIR_SIZE -
            docked.filter { it.color == bus.color }.sumOf { it.seatsLeft }
        // Truck cần nhiều khách mới đầy nên chỉ cần có sẵn một phần
        return ready.maxByOrNull { waiting(it) - it.size.seats / 2 + random.nextInt(4) }
            ?.takeIf { docked.isEmpty() || waiting(it) >= minOf(ENOUGH_WAITING, it.size.seats) }
    }

    private companion object {
        const val ENOUGH_WAITING = 8
        const val TIME_LIMIT = 400f
    }
}
