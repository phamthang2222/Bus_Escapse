package com.phamthang.base.ui.feature.game.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.utils.Disposable

/**
 * Hình xe nhìn từ trên trong thiết kế, dán thẳng xuống mô hình 3D và đổi được theo màu xe.
 * Nửa trên của ảnh: RGB là phần màu cố định, A là độ phủ. Nửa dưới: R là phần nhân với màu xe,
 * G là phần nhân với bình phương màu xe (sắc đậm hơn, dùng cho vằn).
 * Ảnh trải theo chiều dài xe từ [tailZ] tới [noseZ] và rộng [width].
 */
internal class RoofArt(file: String, tailZ: Float, noseZ: Float, width: Float) : Disposable {
    // Cạnh ảnh phải là lũy thừa của 2 thì OpenGL ES 2 mới cho dùng mipmap
    private val texture = Texture(Gdx.files.internal(file), true).apply {
        setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
    }
    private val alongScale = 1f / (noseZ - tailZ)
    private val alongOffset = -tailZ * alongScale
    private val acrossScale = 0.5f / width

    fun bind(shader: ShaderProgram) {
        texture.bind(0)
        shader.setUniformi("u_art", 0)
        shader.setUniformf("u_artPlace", alongScale, acrossScale, alongOffset, 0.25f)
    }

    override fun dispose() = texture.dispose()
}
