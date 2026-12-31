package com.phamthang.base.engine.model

import com.phamthang.base.domain.skin.MapSkin
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapThemeTest {

    @Test
    fun `chi map classic khong dung anh nen, cac map khac deu co san anh`() {
        assertEquals(listOf(MapSkin.CLASSIC), MapSkin.entries.filter { it.theme.backdrop == null })
        for (map in MapSkin.entries) {
            val path = map.theme.backdrop ?: continue
            assertTrue("$map thieu anh $path", File("src/main/assets/$path").isFile)
        }
    }
}
