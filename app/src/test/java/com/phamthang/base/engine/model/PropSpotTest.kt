package com.phamthang.base.engine.model

import com.phamthang.base.data.game.LevelJson
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.belt.Belt
import com.phamthang.base.domain.game.geometry.Layout
import com.phamthang.base.domain.game.geometry.dist
import com.phamthang.base.domain.skin.MapSkin
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class PropSpotTest {
    private val engines = LevelJson.parse(File("src/main/assets/game/levels.json").readText()).map { GameEngine(it) }

    private fun GameEngine.hasTruck() = isTruckDock(Layout.TRUCK_DOCK)

    @Test
    fun `man nao cung con cho cho vat trang tri o hai ben`() {
        engines.forEachIndexed { level, engine ->
            for (side in 0..1) {
                val spot = PropSpot.find(engine.belt, engine.hasTruck(), side)
                assertTrue("Màn ${level + 1} ben $side chi con ${spot.radius}", spot.scale >= 0.5f)
                assertTrue("Màn ${level + 1} dat nham ben", if (side == 0) spot.x < 0 else spot.x > 0)
            }
        }
    }

    @Test
    fun `vat trang tri khong de len loi di cua khach va duong xe chay`() {
        engines.forEachIndexed { level, engine ->
            val belt = engine.belt
            for (side in 0..1) {
                val spot = PropSpot.find(belt, engine.hasTruck(), side)
                val reach = PropModels.RADIUS * spot.scale
                val walkways = List(Belt.SAMPLES) { belt.edge(it, 0f) } + List(400) { belt.queueEdge(side, it * 0.1f, 0f) }
                val gap = walkways.minOf { dist(it.x, it.z, spot.x, spot.z) } - Belt.HALF_WIDTH
                assertTrue("Màn ${level + 1} ben $side de len loi di", gap >= reach)
                val roadTop = if (engine.hasTruck() && side == 1) GroundModel.TRUCK_BAY_TOP else Layout.ROAD_TOP
                assertTrue("Màn ${level + 1} ben $side de len duong", spot.z + reach <= roadTop)
            }
        }
    }

    @Test
    fun `mat dat va vat trang tri cua moi map deu vua mot mesh`() {
        for (map in MapSkin.entries) {
            val theme = map.theme
            val models = listOfNotNull(theme.leftProp, theme.rightProp).map { it() } +
                engines.map { GroundModel(it.belt, it.hasTruck(), theme).build() }
            // Mesh dùng chỉ số 16 bit
            models.forEach { assertTrue("$map co mo hinh ${it.count} dinh", it.count <= 32767) }
        }
    }
}
