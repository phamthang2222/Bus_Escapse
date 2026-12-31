package com.phamthang.base.engine.model

import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.skin.BusSkin
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatModelsTest {

    @Test
    fun `every cat model fits several copies in one mesh`() {
        for (size in BusSize.entries) {
            val copies = busModel(BusSkin.CAT, size).copiesUpTo(8)
            assertTrue("$size chỉ ghép được $copies bản", copies >= 4)
        }
    }

    @Test
    fun `classic truck still fits in one mesh`() {
        assertTrue(busModel(BusSkin.CLASSIC, BusSize.TRUCK).copiesUpTo(8) >= 2)
    }

    @Test
    fun `every size has a power of two art file`() {
        for (size in BusSize.entries) {
            val image = ImageIO.read(File("src/main/assets/game/cat/${size.name.lowercase()}.png"))
            for (side in listOf(image.width, image.height)) assertEquals("$size", 0, side and (side - 1))
        }
    }

    @Test
    fun `marks sit closer to the tail on short cats to keep the arrow visible`() {
        assertTrue(markFromTail(BusSkin.CAT, BusSize.MINI) < markFromTail(BusSkin.CLASSIC, BusSize.MINI))
        assertTrue(markFromTail(BusSkin.CAT, BusSize.SMALL) < markFromTail(BusSkin.CLASSIC, BusSize.SMALL))
    }
}
