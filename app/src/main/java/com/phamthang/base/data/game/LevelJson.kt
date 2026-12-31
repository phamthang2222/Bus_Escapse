package com.phamthang.base.data.game

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.phamthang.base.domain.game.belt.BeltShape
import com.phamthang.base.domain.game.bus.BusColor
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.game.bus.BusSpec
import com.phamthang.base.domain.game.level.Fence
import com.phamthang.base.domain.game.level.Level

/**
 * Đọc assets/game/levels.json. Mỗi màn viết gọn như sau, màu là chữ cái đầu của [BusColor]:
 * - Băng chuyền "SQUARE 22": hình [BeltShape], chứa 22 hàng.
 * - Xe "YB 90 -3 12": màu Y, loại B (chữ cái đầu của [BusSize]), hướng, x, z. Thêm "?" là giấu màu,
 *   "*4" là đóng băng tới khi chở đầy 4 xe, "key" là có chìa khóa,
 *   "spin" là xe đổi hướng, "=1" là nối xích với xe cùng số.
 * - Rào "90 0 6 5": hướng, x, z, mở sau 5 xe. Số cuối bằng 0 là rào khóa.
 * - Khách "C12 Y6": 12 cặp CYAN rồi 6 cặp YELLOW.
 */
object LevelJson {

    fun parse(json: String): List<Level> =
        JsonParser.parseString(json).asJsonArray.map { level(it.asJsonObject) }

    private fun level(json: JsonObject): Level {
        val (beltShape, beltRows) = json["belt"].asString.split(" ")
        return Level(
            buses = json.strings("buses").map(::bus),
            ring = pairs(json["ring"].asString),
            leftQueue = pairs(json["left"].asString),
            rightQueue = pairs(json["right"].asString),
            fences = json.strings("fences").map(::fence),
            openDocks = json["docks"].asInt,
            lives = json["lives"].asInt,
            difficulty = json["difficulty"].asInt,
            beltShape = BeltShape.valueOf(beltShape),
            beltRows = beltRows.toInt()
        )
    }

    private fun JsonObject.strings(name: String) = getAsJsonArray(name).map { it.asString }

    private fun bus(text: String): BusSpec {
        val parts = text.split(" ")
        val extras = parts.drop(4)
        return BusSpec(
            color = color(parts[0][0]),
            size = BusSize.entries.first { it.name[0] == parts[0][1] },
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

    private fun pairs(text: String): List<BusColor> = text.split(" ").filter { it.isNotEmpty() }.flatMap { group ->
        List(group.drop(1).toInt()) { color(group[0]) }
    }

    private fun color(letter: Char) = BusColor.entries.first { it.name[0] == letter }
}
