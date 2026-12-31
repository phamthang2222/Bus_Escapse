package com.phamthang.base.data.game

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.levelgen.Difficulty
import com.phamthang.base.levelgen.LevelBot
import com.phamthang.base.levelgen.TestLevels
import java.util.stream.IntStream
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kiểm tra mọi màn trong assets/game/levels.json. */
class LevelsTest {

    @Test
    fun `so ghe bang so khach cua tung mau`() = forEachLevel { name, level ->
        for (color in BusColor.entries) {
            val seats = level.buses.filter { it.color == color }.sumOf { it.size.seats }
            val passengers = level.passengerPairs.count { it == color } * Layout.PAIR_SIZE
            assertEquals("$name, màu $color", seats, passengers)
        }
    }

    @Test
    fun `xe va rao khong xep chong len nhau`() = forEachLevel { name, level ->
        val buses = GameEngine(level).buses
        for (a in buses) {
            for (b in buses) if (a.id < b.id) assertFalse("$name: xe ${a.id} chồng xe ${b.id}", a.parkedBox().overlaps(b.parkedBox()))
            for (fence in level.fences) assertFalse("$name: xe ${a.id} chồng rào", a.parkedBox().overlaps(fence.box))
        }
    }

    @Test
    fun `moi man dung thong so cua do kho`() = forEachLevel { name, level ->
        val difficulty = Difficulty.all[level.difficulty - 1]
        assertTrue(name, level.buses.size in difficulty.buses)
        assertEquals(name, difficulty.trucks, level.buses.count { it.size == BusSize.TRUCK })
        assertEquals(name, difficulty.shape, level.beltShape)
        assertEquals(name, difficulty.belt, level.beltRows)
        assertEquals(name, difficulty.docks, level.openDocks)
        assertEquals(name, difficulty.lives, level.lives)
        assertTrue(name, level.fences.count { it.openAfter == 0 } in difficulty.keyFences)
        assertTrue(name, level.fences.count { it.openAfter > 0 } in difficulty.countdownFences)
        assertTrue(name, level.buses.count { it.isHidden } in difficulty.hidden)
        assertTrue(name, level.buses.count { it.frozenFor > 0 } in difficulty.frozen)
        assertTrue(name, level.buses.count { it.isSpinner } in difficulty.spinners)
        assertTrue(name, level.buses.count { it.link != 0 } / 2 in difficulty.pairs)
        assertEquals(name, if (difficulty.keyFences.first > 0) 1 else 0, level.buses.count { it.hasKey })
    }

    @Test
    fun `xe noi xich luon di theo cap va moi xe chi co mot dau`() = forEachLevel { name, level ->
        level.buses.filter { it.link != 0 }.groupBy { it.link }.values.forEach { assertEquals(name, 2, it.size) }
        for (bus in level.buses) {
            val marks = listOf(bus.isHidden, bus.hasKey, bus.frozenFor > 0, bus.isSpinner, bus.link != 0)
            assertTrue("$name: xe có nhiều hơn một dấu", marks.count { it } <= 1)
        }
    }

    @Test
    fun `Truck khong mang chuong ngai nao`() = forEachLevel { name, level ->
        for (bus in level.buses.filter { it.size == BusSize.TRUCK }) {
            assertFalse(name, bus.isHidden || bus.hasKey || bus.frozenFor > 0 || bus.isSpinner || bus.link != 0)
        }
    }

    @Test
    fun `moi do kho co mot man va do kho tang dan`() {
        assertEquals((1..10).toList(), TestLevels.all.map { it.difficulty })
    }

    @Test
    fun `man nao cung thang duoc ma khong can mo them ben`() = forEachLevel { name, level ->
        assertTrue("$name không thắng được sau 20 lượt thử", (1..20).any { game -> LevelBot.entries.any { it.wins(level, Random(game)) } })
    }

    private fun forEachLevel(check: (String, Level) -> Unit) = IntStream.range(0, TestLevels.all.size).parallel()
        .forEach { check("Màn ${it + 1}", TestLevels.all[it]) }
}
