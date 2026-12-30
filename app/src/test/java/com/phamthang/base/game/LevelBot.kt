package com.phamthang.base.game

import com.phamthang.base.domain.game.Bus
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import kotlin.random.Random

/** Người chơi máy, không bao giờ đâm xe và không mở thêm ô bến. */
enum class LevelBot {
    /** Chạm đại một xe không bị chắn, không nhìn màu khách. */
    CARELESS,

    /** Ưu tiên màu đang có nhiều khách trong vòng tròn và chờ khi chưa có màu hợp. */
    CAREFUL;

    /** Tỉ lệ thắng, từ 0 tới 1. */
    fun winRate(level: Level, games: Int): Float = (1..games).count { wins(level, Random(it)) } / games.toFloat()

    fun wins(level: Level, random: Random): Boolean {
        val engine = GameEngine(level)
        var time = 0f
        while (engine.status == GameStatus.Playing && time < TIME_LIMIT) {
            repeat(15) { engine.update(1f / 30f) }
            time += 0.5f
            choose(engine, level, random)?.let(engine::tapBus)
        }
        return engine.status == GameStatus.Won && engine.crashes == 0
    }

    private fun choose(engine: GameEngine, level: Level, random: Random): Bus? {
        val docked = engine.buses.filter { it.state == BusState.ARRIVING || it.state == BusState.DOCKED }
        val freeDocks = level.openDocks - docked.size
        val ready = engine.buses.filter {
            it.state == BusState.PARKED && engine.iceLeft(it) == 0 && !engine.isBlocked(it) &&
                freeDocks >= if (engine.partnerOf(it) == null) 1 else 2
        }
        if (this == CARELESS) return if (random.nextBoolean()) ready.randomOrNull(random) else null

        fun waiting(bus: Bus) = engine.ring.count { it?.color == bus.color } * Layout.ROW_SIZE -
            docked.filter { it.color == bus.color }.sumOf { it.seatsLeft }
        return ready.maxByOrNull { waiting(it) + random.nextInt(12) }?.takeIf { docked.isEmpty() || waiting(it) >= 8 }
    }

    private companion object {
        const val TIME_LIMIT = 400f
    }
}
