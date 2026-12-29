package com.phamthang.base.ui.feature.game.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import com.phamthang.base.domain.game.Layout

/** Nhãn Ads ở góc dấu cộng của ô bến bị khóa. Muốn đổi hình thì thay file assets/game/ads_badge.png. */
internal class DockBadges : Disposable {
    private val texture = Texture(Gdx.files.internal("game/ads_badge.png"), true).apply {
        setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
    }
    private val sprites = SpriteBatch(Layout.DOCK_COUNT)
    private val point = Vector3()

    fun resize(width: Int, height: Int) {
        sprites.projectionMatrix.setToOrtho2D(0f, 0f, width.toFloat(), height.toFloat())
    }

    fun begin() = sprites.begin()
    fun end() = sprites.end()

    /** [unit] là số điểm ảnh ứng với một đơn vị độ dài trên sân. */
    fun draw(camera: Camera, dock: Int, unit: Float) {
        camera.project(point.set(Layout.dockX(dock) + OFFSET_X, 0f, Layout.DOCK_Z + OFFSET_Z))
        val size = unit * SIZE
        sprites.draw(texture, point.x - size / 2, point.y - size / 2, size, size)
    }

    override fun dispose() {
        sprites.dispose()
        texture.dispose()
    }

    private companion object {
        const val SIZE = 2.3f
        const val OFFSET_X = 0.95f
        const val OFFSET_Z = -1.35f
    }
}
