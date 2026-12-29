package com.phamthang.base.ui.feature.game.scene

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Disposable
import com.phamthang.base.domain.game.Bus

/** Số ghế còn trống hiện dưới mỗi xe đang đậu. */
internal class SeatLabels : Disposable {
    private val texture = Texture(Gdx.files.internal("game/digits.png"), true).apply {
        setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
    }
    private val digits = Array(10) { TextureRegion(texture, it * CELL_W, 0, CELL_W, CELL_H) }
    private val pill = TextureRegion(texture, 10 * CELL_W, 0, 2 * CELL_W, CELL_H)
    private val sprites = SpriteBatch(100)
    private val point = Vector3()

    fun resize(width: Int, height: Int) {
        sprites.projectionMatrix.setToOrtho2D(0f, 0f, width.toFloat(), height.toFloat())
    }

    fun begin() = sprites.begin()
    fun end() = sprites.end()

    fun draw(camera: Camera, bus: Bus, x: Float, z: Float, unit: Float) {
        camera.project(point.set(x, 0f, z))
        val h = unit * 1.75f
        val w = unit * 3.1f
        sprites.setColor(bus.color.r * 0.72f, bus.color.g * 0.72f, bus.color.b * 0.72f, 1f)
        sprites.draw(pill, point.x - w / 2, point.y - h / 2, w, h)
        sprites.setColor(1f, 1f, 1f, 1f)
        val dh = h * 0.72f
        val dw = dh * CELL_W / CELL_H
        val step = dw * 0.92f
        val value = bus.seatsLeft
        val tens = value / 10
        val start = point.x - (if (tens > 0) step else 0f) / 2 - dw / 2
        if (tens > 0) sprites.draw(digits[tens], start, point.y - dh / 2, dw, dh)
        sprites.draw(digits[value % 10], if (tens > 0) start + step else start, point.y - dh / 2, dw, dh)
    }

    override fun dispose() {
        sprites.dispose()
        texture.dispose()
    }

    private companion object {
        const val CELL_W = 96
        const val CELL_H = 128
    }
}
