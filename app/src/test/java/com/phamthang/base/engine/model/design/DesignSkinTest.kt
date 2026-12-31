package com.phamthang.base.engine.model.design

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.engine.model.busModel
import com.phamthang.base.engine.model.markFromTail
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSkinTest {
    private val skins = BusSkin.entries.mapNotNull { skin -> DesignSkin.of(skin)?.let { skin to it } }

    private fun forEachBus(check: (String, DesignSkin, BusSize) -> Unit) {
        for ((skin, design) in skins) for (size in BusSize.entries) check("$skin $size", design, size)
    }

    @Test
    fun `every ready skin except classic is drawn in figma`() {
        assertEquals(BusSkin.entries.filter { it.isReady } - BusSkin.CLASSIC, skins.map { it.first })
        assertNull(DesignSkin.of(BusSkin.CLASSIC))
    }

    @Test
    fun `every model fits several copies in one mesh`() = forEachBus { name, design, size ->
        val copies = design.model(size).copiesUpTo(8)
        assertTrue("$name chỉ ghép được $copies bản", copies >= 4)
    }

    @Test
    fun `classic truck still fits in one mesh`() {
        assertTrue(busModel(BusSkin.CLASSIC, BusSize.TRUCK).copiesUpTo(8) >= 2)
    }

    @Test
    fun `every size has a power of two art file`() = forEachBus { name, design, size ->
        val image = ImageIO.read(File("src/main/assets/${design.artFile(size)}"))
        for (side in listOf(image.width, image.height)) assertEquals(name, 0, side and (side - 1))
    }

    @Test
    fun `art covers the whole parking box of the bus`() = forEachBus { name, design, size ->
        val shape = design.shape(size)
        val half = size.length / 2
        assertTrue("$name mũi", shape.z(0f) in -half - 0.4f..-half + 0.4f)
        assertTrue("$name đuôi", shape.z(shape.artLength) >= half - 0.4f)
        assertTrue("$name ngang", shape.artWidth * shape.unit in size.width - 0.3f..size.width + 0.4f)
    }

    @Test
    fun `marks sit near the tail and never far behind it`() = forEachBus { name, design, size ->
        assertTrue(name, design.markFromTail(size) in -0.2f..1.05f)
    }

    @Test
    fun `marks sit closer to the tail on short cats to keep the arrow visible`() {
        assertTrue(markFromTail(BusSkin.CAT, BusSize.MINI) < markFromTail(BusSkin.CLASSIC, BusSize.MINI))
        assertTrue(markFromTail(BusSkin.CAT, BusSize.SMALL) < markFromTail(BusSkin.CLASSIC, BusSize.SMALL))
    }
}
