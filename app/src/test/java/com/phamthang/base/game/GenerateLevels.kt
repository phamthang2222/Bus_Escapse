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
 * LEVELS_PER_DIFFICULTY là số màn của mỗi độ khó, ví dụ 30 thì ra 300 màn:
 *
 * `LEVELS_PER_DIFFICULTY=30 ./gradlew testDebugUnitTest --tests "*GenerateLevels*"`
 */
class GenerateLevels {

    @Test
    fun generate() {
        val perDifficulty = System.getenv("LEVELS_PER_DIFFICULTY")?.toIntOrNull()
        assumeNotNull(perDifficulty)
        val count = perDifficulty ?: return
        val levels = IntStream.range(0, Difficulty.all.size * count).parallel()
            .mapToObj { create(Difficulty.all[it / count], it % count, count) }
            .toList()
        TestLevels.file.writeText(levels.joinToString(",\n", "[\n", "\n]\n", transform = ::toJson))
    }

    /**
     * Sinh màn thứ [index] trong [count] màn của một độ khó: thử nhiều màn, lấy màn có tỉ lệ thắng gần mức mong muốn nhất.
     * Hình bãi và hướng xe thay phiên nhau để hai màn liền nhau không giống nhau.
     */
    private fun create(difficulty: Difficulty, index: Int, count: Int): Level {
        val progress = if (count == 1) 0.5f else index / (count - 1f)
        val style = index + difficulty.number
        val target = difficulty.target
        val wanted = target.endInclusive + (target.start - target.endInclusive) * progress
        val firstSeed = (difficulty.number * 1000 + index) * 1000
        val candidates = ArrayList<Pair<Level, Float>>()
        var seed = firstSeed
        while (candidates.none { abs(it.second - wanted) <= CLOSE_ENOUGH } && seed < firstSeed + MAX_SEEDS) {
            // Có kiểu bãi khó ra màn hợp lệ, thử mãi không được thì đổi sang kiểu khác
            val turn = style + (seed - firstSeed) / SEEDS_PER_STYLE
            val shape = LotShape.entries[turn % LotShape.entries.size]
            val flow = LotFlow.entries[turn % LotFlow.entries.size]
            val level = LevelGenerator(difficulty, progress, shape, flow, seed++).create() ?: continue
            // Chơi vài ván trước để loại nhanh màn quá dễ hoặc quá khó
            if (LevelBot.CARELESS.winRate(level, FEW_GAMES) !in target.widened()) continue
            val rate = LevelBot.CARELESS.winRate(level, GAMES)
            if (rate in target && isFair(level, rate, difficulty.minFair)) candidates += level to rate
        }
        val best = checkNotNull(candidates.minByOrNull { abs(it.second - wanted) }) { "Không sinh được độ khó ${difficulty.number}, màn $index" }
        println("Độ khó ${difficulty.number}, màn ${index + 1}: ${best.first.buses.size} xe, chơi bừa thắng ${(best.second * 100).toInt()}%, thử ${seed - firstSeed} màn")
        return best.first
    }

    /** Có cách chơi thắng đủ thường xuyên mà không cần mở thêm ô bến. */
    private fun isFair(level: Level, carelessRate: Float, minRate: Float) =
        carelessRate >= minRate || LevelBot.CAREFUL.winRate(level, FAIR_GAMES) >= minRate

    private fun ClosedFloatingPointRange<Float>.widened() = start - 0.15f..endInclusive + 0.15f

    private fun toJson(level: Level): String {
        val buses = level.buses.joinToString(", ") { bus ->
            val size = if (bus.size == BusSize.BIG) 'B' else 'S'
            val extras = listOfNotNull(
                "?".takeIf { bus.isHidden }, "*${bus.frozenFor}".takeIf { bus.frozenFor > 0 }, "key".takeIf { bus.hasKey },
                "spin".takeIf { bus.isSpinner }, "=${bus.link}".takeIf { bus.link != 0 }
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
        const val CLOSE_ENOUGH = 0.04f
        const val MAX_SEEDS = 240
        const val SEEDS_PER_STYLE = 80
        const val GAMES = 40
        const val FAIR_GAMES = 20
        const val FEW_GAMES = 6
    }
}

/** Các màn thật của game, đọc từ assets. */
object TestLevels {
    val file = File("src/main/assets/game/levels.json")
    val all: List<Level> by lazy { com.phamthang.base.repository.LevelJson.parse(file.readText()) }
}
