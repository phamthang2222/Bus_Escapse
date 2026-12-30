package com.phamthang.base.repository

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusSize
import com.phamthang.base.domain.game.BusSpec
import com.phamthang.base.domain.game.Fence
import com.phamthang.base.domain.game.Level

/**
 * Đọc assets/game/levels.json. Mỗi màn viết gọn như sau, màu là chữ cái đầu của [BusColor]:
 * - Xe "YB 90 -3 12": màu Y, cỡ B (lớn) hoặc S (nhỏ), hướng, x, z. Thêm "?" là giấu màu,
 *   "*4" là đóng băng tới khi chở đầy 4 xe, "key" là có chìa khóa,
 *   "spin" là xe đổi hướng, "=1" là nối xích với xe cùng số.
 * - Rào "90 0 6 5": hướng, x, z, mở sau 5 xe. Số cuối bằng 0 là rào khóa.
 * - Khách "C12 Y6": 12 hàng CYAN rồi 6 hàng YELLOW, mỗi hàng 4 người.
 */
object LevelJson {

    fun parse(json: String): List<Level> =
        JsonParser.parseString(json).asJsonArray.map { level(it.asJsonObject) }

    private fun level(json: JsonObject) = Level(
        buses = json.strings("buses").map(::bus),
        ring = rows(json["ring"].asString),
        leftQueue = rows(json["left"].asString),
        rightQueue = rows(json["right"].asString),
        fences = json.strings("fences").map(::fence),
        openDocks = json["docks"].asInt,
        lives = json["lives"].asInt,
        difficulty = json["difficulty"].asInt
    )

    private fun JsonObject.strings(name: String) = getAsJsonArray(name).map { it.asString }

    private fun bus(text: String): BusSpec {
        val parts = text.split(" ")
        val extras = parts.drop(4)
        return BusSpec(
            color = color(parts[0][0]),
            size = if (parts[0][1] == 'B') BusSize.BIG else BusSize.SMALL,
            angle = parts[1].toFloat(),
            x = parts[2].toFloat(),
            z = parts[3].toFloat(),
            isHidden = "?" in extras,
            frozenFor = extras.firstOrNull { it.startsWith("*") }?.drop(1)?.toInt() ?: 0,
            hasKey = "key" in extras,
            isSpinner = "spin" in extras,
            link = extras.firstOrNull { it.startsWith("=") }?.drop(1)?.toInt() ?: 0
        )
    }

    private fun fence(text: String): Fence {
        val parts = text.split(" ")
        return Fence(parts[0].toFloat(), parts[1].toFloat(), parts[2].toFloat(), parts[3].toInt())
    }

    private fun rows(text: String): List<BusColor> = text.split(" ").filter { it.isNotEmpty() }.flatMap { group ->
        List(group.drop(1).toInt()) { color(group[0]) }
    }

    private fun color(letter: Char) = BusColor.entries.first { it.name[0] == letter }
}
