package com.phamthang.base.engine.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Disposable

/**
 * Ảnh nền phủ kín màn hình dưới sân chơi, luôn vừa bề ngang để hai bên mép không bị cắt. Màn hình cao hơn
 * thiết kế thì ảnh giãn thêm theo chiều dọc, thấp hơn thì cắt bớt trên và dưới.
 * Ảnh có [split] thì khu dưới được neo vào mép dưới của đường, để hàng cây ngăn hai khu nằm khuất dưới đường.
 */
internal class Backdrop(file: String, private val split: Float?) : Disposable {
    // Cạnh ảnh phải là lũy thừa của 2 thì OpenGL ES 2 mới cho dùng mipmap
    private val texture = Texture(Gdx.files.internal(file), true).apply {
        setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
    }
    private val sprites = SpriteBatch(2)
    private val whole = TextureRegion(texture)
    private val upper = TextureRegion(texture, 0f, 0f, 1f, split ?: 1f)
    private val lower = TextureRegion(texture, 0f, split ?: 0f, 1f, 1f)

    /** [roadBottom] là độ cao mép dưới của đường trên màn hình, tính từ đáy lên. */
    fun draw(width: Float, height: Float, roadBottom: Float) {
        sprites.projectionMatrix.setToOrtho2D(0f, 0f, width, height)
        sprites.begin()
        if (split == null) {
            val h = maxOf(height, width * DESIGN_RATIO)
            sprites.draw(whole, 0f, (height - h) / 2, width, h)
        } else {
            val upperHeight = maxOf(height - roadBottom, width * DESIGN_RATIO * split)
            sprites.draw(upper, 0f, height - upperHeight, width, upperHeight)
            val lowerHeight = maxOf(roadBottom / (1 - HIDDEN_UNDER_ROAD), width * DESIGN_RATIO * (1 - split))
            sprites.draw(lower, 0f, roadBottom - lowerHeight * (1 - HIDDEN_UNDER_ROAD), width, lowerHeight)
        }
        sprites.end()
    }

    override fun dispose() {
        sprites.dispose()
        texture.dispose()
    }

    private companion object {
        /** Chiều cao chia chiều rộng của ảnh trong thiết kế (360 x 800). */
        const val DESIGN_RATIO = 800f / 360f

        /** Phần đầu khu dưới nằm khuất dưới đường, so với chiều cao khu dưới. */
        const val HIDDEN_UNDER_ROAD = 0.05f
    }
}
