package com.phamthang.base.game

import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.Level
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.File
import java.util.stream.IntStream
import kotlin.math.abs

/**
 * Công cụ sinh lại assets/game/levels.json, không chạy cùng unit test thường.
 * LEVELS_PER_DIFFICULTY là số màn của mỗi độ khó, ví dụ 1 thì ra 10 màn, 50 thì ra 500 màn:
 *
 * `LEVELS_PER_DIFFICULTY=1 ./gradlew testDebugUnitTest --tests "*GenerateLevels*"`
 */
class GenerateLevels {

    @Test
    fun generate() {
        val perDifficulty = System.getenv("LEVELS_PER_DIFFICULTY")?.toIntOrNull()
        assumeNotNull(perDifficulty)
        val count = perDifficulty ?: return
        val levels = IntStream.range(0, Difficulty.all.size * count).parallel()
            .mapToObj { create(Difficulty.all[it / count], if (count == 1) 0.5f else it % count / (count - 1f), it * 1000) }
            .toList()
        TestLevels.file.writeText(levels.joinToString(",\n", "[\n", "\n]\n", transform = ::toJson))
    }

    /** Thử nhiều màn, lấy màn có tỉ lệ thắng gần giữa khoảng mong muốn nhất. */
    private fun create(difficulty: Difficulty, progress: Float, firstSeed: Int): Level {
        val middle = (difficulty.target.start + difficulty.target.endInclusive) / 2
        val candidates = ArrayList<Pair<Level, Float>>()
        var seed = firstSeed
        while (candidates.size < CANDIDATES && seed < firstSeed + MAX_SEEDS) {
            val level = LevelGenerator(difficulty, progress, seed++).create() ?: continue
            // Chơi vài ván trước để loại nhanh màn quá dễ hoặc quá khó
            if (LevelBot.CARELESS.winRate(level, FEW_GAMES) !in difficulty.target.widened()) continue
            val rate = LevelBot.CARELESS.winRate(level, GAMES)
            if (rate in difficulty.target && LevelBot.CAREFUL.winRate(level, GAMES) >= MIN_CAREFUL_RATE) candidates += level to rate
        }
        val best = checkNotNull(candidates.minByOrNull { abs(it.second - middle) }) { "Không sinh được độ khó ${difficulty.number}" }
        println("Độ khó ${difficulty.number}: ${best.first.buses.size} xe, chơi bừa thắng ${(best.second * 100).toInt()}%, thử ${seed - firstSeed} màn")
        return best.first
    }

    private fun ClosedFloatingPointRange<Float>.widened() = start - 0.15f..endInclusive + 0.15f

    private fun toJson(level: Level): String {
        val buses = level.buses.joinToString(", ") { bus ->
            val size = if (bus.size == BusSize.BIG) 'B' else 'S'
            val extras = listOfNotNull(
                "?".takeIf { bus.isHidden }, "*${bus.frozenFor}".takeIf { bus.frozenFor > 0 }, "key".takeIf { bus.hasKey }
            )
            (listOf("${bus.color.name[0]}$size", number(bus.angle), number(bus.x), number(bus.z)) + extras)
                .joinToString(" ", "\"", "\"")
        }
        val fences = level.fences.joinToString(", ") {
            "\"${number(it.angle)} ${number(it.x)} ${number(it.z)} ${it.openAfter}\""
        }
        return """
            {
              "difficulty": ${level.difficulty}, "docks": ${level.openDocks}, "lives": ${level.lives},
              "buses": [$buses],
              "fences": [$fences],
              "ring": "${rows(level.ring)}",
              "left": "${rows(level.leftQueue)}",
              "right": "${rows(level.rightQueue)}"
            }
        """.trimIndent()
    }

    private fun number(value: Float) = if (value % 1f == 0f) "${value.toInt()}" else "%.2f".format(java.util.Locale.US, value)

    private fun rows(colors: List<BusColor>): String {
        val groups = ArrayList<Pair<BusColor, Int>>()
        for (color in colors) {
            val last = groups.lastOrNull()
            if (last?.first == color) groups[groups.lastIndex] = color to last.second + 1 else groups += color to 1
        }
        return groups.joinToString(" ") { "${it.first.name[0]}${it.second}" }
    }

    private companion object {
        const val CANDIDATES = 3
        const val MAX_SEEDS = 200
        const val GAMES = 20
        const val FEW_GAMES = 6
        const val MIN_CAREFUL_RATE = 0.3f
    }
}

/** Các màn thật của game, đọc từ assets. */
object TestLevels {
    val file = File("src/main/assets/game/levels.json")
    val all: List<Level> by lazy { com.phamthang.base.repository.LevelJson.parse(file.readText()) }
}
