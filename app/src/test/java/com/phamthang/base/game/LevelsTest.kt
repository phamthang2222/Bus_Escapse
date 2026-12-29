package com.phamthang.base.game

import com.phamthang.base.domain.game.Bus
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusState
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.Layout
import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Levels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Kiểm tra dữ liệu màn chơi. Thêm màn mới vào [Levels] là được kiểm tra tự động. */
class LevelsTest {

    @Test
    fun `so ghe bang so khach cua tung mau`() = forEachLevel { name, level ->
        for (color in BusColor.entries) {
            val seats = level.buses.filter { it.color == color }.sumOf { it.size.seats }
            val passengers = level.passengerRows.count { it == color } * Layout.ROW_SIZE
            assertEquals("$name, màu $color", seats, passengers)
        }
    }

    @Test
    fun `cac xe khong xep chong len nhau`() = forEachLevel { name, level ->
        val buses = GameEngine(level).buses
        for (a in buses) for (b in buses) {
            if (a.id < b.id) assertFalse("$name: xe ${a.id} chồng xe ${b.id}", a.parkedBox().overlaps(b.parkedBox()))
        }
    }

    @Test
    fun `man nao cung thang duoc voi 4 ben va khong dam lan nao`() = forEachLevel { name, level ->
        assertTrue("$name không thắng được sau 20 lượt thử", (1..20).any { winsWithoutCrash(level, Random(it)) })
    }

    /** Người chơi máy: chọn xe không bị chắn, ưu tiên màu đang có nhiều khách trong vòng. */
    private fun winsWithoutCrash(level: Level, random: Random): Boolean {
        val engine = GameEngine(level)
        var time = 0f
        while (engine.status == GameStatus.Playing && time < 300f) {
            repeat(15) { engine.update(1f / 30f) }
            time += 0.5f
            chooseBus(engine, random)?.let(engine::tapBus)
        }
        return engine.status == GameStatus.Won && engine.crashes == 0
    }

    private fun chooseBus(engine: GameEngine, random: Random): Bus? {
        val docked = engine.buses.filter { it.state == BusState.ARRIVING || it.state == BusState.DOCKED }
        if (docked.size >= Layout.DOCKS_OPEN_AT_START) return null
        fun waiting(color: BusColor) = engine.ring.count { it?.color == color } * Layout.ROW_SIZE -
            docked.filter { it.color == color }.sumOf { it.seatsLeft }
        return engine.buses
            .filter { it.state == BusState.PARKED && !engine.isBlocked(it) }
            .maxByOrNull { waiting(it.color) + random.nextInt(12) }
            ?.takeIf { docked.isEmpty() || waiting(it.color) >= 8 }
    }

    private fun forEachLevel(check: (String, Level) -> Unit) =
        Levels.all.forEachIndexed { index, level -> check("Màn ${index + 1}", level) }
}
